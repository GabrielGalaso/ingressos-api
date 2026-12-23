package io.github.gabrielgalaso.ingressos_api.service;


import io.github.gabrielgalaso.ingressos_api.dto.ClienteResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.IngressoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.*;
import io.github.gabrielgalaso.ingressos_api.exception.AcessoNegadoException;
import io.github.gabrielgalaso.ingressos_api.exception.ConflitoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.exception.RegraNegocioException;
import io.github.gabrielgalaso.ingressos_api.fila.IngressosEmitidosEvent;
import io.github.gabrielgalaso.ingressos_api.repository.AssentoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import io.github.gabrielgalaso.ingressos_api.repository.IngressoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.ReservaRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReservaService {

    private static final int LIMITE_POR_EVENTO = 4;
    private static final int MINUTOS_PARA_PAGAR = 10;

    private final ReservaRepository reservaRepository;
    private final ClienteRepository clienteRepository;
    private final AssentoRepository assentoRepository;
    private final IngressoRepository ingressoRepository;
    private final ApplicationEventPublisher eventos;

    @Transactional
    public ReservaResponseDTO criar(Long clienteId, ReservaRequestDTO dto) {

        // Regra 1: o cliente existe (o id vem do token)
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cliente com id " + clienteId + " não encontrado"));

        // Regra 2: todos os assentos existem
        List<Assento> assentos = assentoRepository.findAllById(dto.assentoIds());
        if (assentos.size() != dto.assentoIds().size()) {
            throw new RecursoNaoEncontradoException("Um ou mais assentos não foram encontrados");
        }

        // Regra 3: todos do mesmo evento
        long qtdEventos = assentos.stream()
                .map(a -> a.getSetor().getEvento().getId())
                .distinct()
                .count();
        if (qtdEventos > 1) {
            throw new RegraNegocioException("Todos os assentos devem ser do mesmo evento");
        }
        Evento evento = assentos.get(0).getSetor().getEvento();

        // Regra 4: o evento ainda não aconteceu
        if (evento.getDataHora().isBefore(LocalDateTime.now())) {
            throw new RegraNegocioException("Não é possível reservar um evento que já aconteceu");
        }

        // Regra 5: todos disponíveis
        List<String> indisponiveis = assentos.stream()
                .filter(a -> a.getStatus() != StatusAssento.DISPONIVEL)
                .map(a -> a.getFila() + a.getNumero())
                .toList();
        if (!indisponiveis.isEmpty()) {
            throw new ConflitoException("Assentos indisponíveis: " + indisponiveis);
        }

        // Regra 6: limite de 4 por cliente no evento
        long jaReservados = reservaRepository.contarAssentosDoClienteNoEvento(
                cliente.getId(), evento.getId(),
                List.of(StatusReserva.PENDENTE, StatusReserva.CONFIRMADA));
        if (jaReservados + assentos.size() > LIMITE_POR_EVENTO) {
            throw new RegraNegocioException("Limite de " + LIMITE_POR_EVENTO
                    + " ingressos por evento. Você já tem " + jaReservados);
        }


        // Passou em tudo: reserva os assentos
        assentos.forEach(a -> a.setStatus(StatusAssento.RESERVADO));

        BigDecimal total = assentos.stream()
                .map(a -> a.getSetor().getPreco())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Reserva reserva = new Reserva();
        reserva.setCliente(cliente);
        reserva.setEvento(evento);
        reserva.setAssentos(assentos);
        reserva.setStatus(StatusReserva.PENDENTE);
        reserva.setValorTotal(total);

        LocalDateTime agora = LocalDateTime.now();
        reserva.setCriadaEm(agora);
        reserva.setExpiraEm(agora.plusMinutes(MINUTOS_PARA_PAGAR));

        return ReservaResponseDTO.from(reservaRepository.save(reserva));
    }

    public ReservaResponseDTO findById(Long id, Long clienteId) {
        return ReservaResponseDTO.from(buscarDoCliente(id, clienteId));
    }

    @Transactional
    public List<IngressoResponseDTO> pagar(Long reservaId, Long clienteId) {

        Reserva reserva = buscarDoCliente(reservaId, clienteId);

        if (reserva.getStatus() != StatusReserva.PENDENTE) {
            throw new RegraNegocioException(
                    "Não é possível pagar uma reserva com status " + reserva.getStatus());
        }

        if (LocalDateTime.now().isAfter(reserva.getExpiraEm())) {
            throw new RegraNegocioException("O prazo de pagamento desta reserva expirou");
        }

        reserva.setStatus(StatusReserva.CONFIRMADA);

        LocalDateTime agora = LocalDateTime.now();
        List<Ingresso> ingressos = new ArrayList<>();

        for (Assento assento : reserva.getAssentos()) {
            assento.setStatus(StatusAssento.VENDIDO);

            Ingresso ingresso = new Ingresso();
            ingresso.setCodigo(UUID.randomUUID().toString());
            ingresso.setReserva(reserva);
            ingresso.setAssento(assento);
            ingresso.setPrecoPago(assento.getSetor().getPreco());
            ingresso.setStatus(StatusIngresso.VALIDO);
            ingresso.setEmitidoEm(agora);

            ingressos.add(ingresso);
        }

        List<Ingresso> salvos = ingressoRepository.saveAll(ingressos);

        // avisa que há ingressos novos; o PublicadorFilaPdf manda para o SQS depois do commit
        eventos.publishEvent(new IngressosEmitidosEvent(
                salvos.stream().map(Ingresso::getCodigo).toList()));

        return salvos.stream()
                .map(IngressoResponseDTO::from)
                .toList();
    }

    private static final int HORAS_MINIMAS_PARA_CANCELAR = 48;

    @Transactional
    public ReservaResponseDTO cancelar(Long reservaId, Long clienteId) {

        Reserva reserva = buscarDoCliente(reservaId, clienteId);

        StatusReserva status = reserva.getStatus();
        if (status != StatusReserva.PENDENTE && status != StatusReserva.CONFIRMADA) {
            throw new RegraNegocioException("Não é possível cancelar uma reserva com status " + status);
        }

        if (status == StatusReserva.CONFIRMADA) {
            LocalDateTime limite = reserva.getEvento().getDataHora().minusHours(HORAS_MINIMAS_PARA_CANCELAR);
            if (LocalDateTime.now().isAfter(limite)) {
                throw new RegraNegocioException("Cancelamento permitido somente até "
                        + HORAS_MINIMAS_PARA_CANCELAR + "h antes do evento");
            }

            ingressoRepository.findByReservaId(reservaId)
                    .forEach(i -> i.setStatus(StatusIngresso.CANCELADO));
        }

        reserva.setStatus(StatusReserva.CANCELADA);
        reserva.getAssentos().forEach(a -> a.setStatus(StatusAssento.DISPONIVEL));

        return ReservaResponseDTO.from(reserva);
    }

    // Busca a reserva e confere se ela é de quem está logado
    private Reserva buscarDoCliente(Long reservaId, Long clienteId) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Reserva com id " + reservaId + " não encontrada"));

        if (!reserva.getCliente().getId().equals(clienteId)) {
            throw new AcessoNegadoException("Esta reserva pertence a outro cliente");
        }
        return reserva;
    }
}
