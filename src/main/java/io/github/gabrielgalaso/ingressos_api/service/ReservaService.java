package io.github.gabrielgalaso.ingressos_api.service;


import io.github.gabrielgalaso.ingressos_api.dto.ClienteResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.IngressoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.*;
import io.github.gabrielgalaso.ingressos_api.exception.ConflitoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.exception.RegraNegocioException;
import io.github.gabrielgalaso.ingressos_api.repository.AssentoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import io.github.gabrielgalaso.ingressos_api.repository.IngressoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.ReservaRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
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

    @Transactional
    public ReservaResponseDTO criar(ReservaRequestDTO dto) {

        // Regra 1: o cliente existe
        Cliente cliente = clienteRepository.findById(dto.clienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cliente com id " + dto.clienteId() + " não encontrado"));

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

        // ⚠️ TEMPORÁRIO: só pra provar a condição de corrida. REMOVER depois!
        try { Thread.sleep(10000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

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

    public ReservaResponseDTO findById(long id){
        return reservaRepository.findById(id)
                .map(ReservaResponseDTO::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva com id " + id + " não encontrado"));
    }

    @Transactional
    public List<IngressoResponseDTO> pagar(Long reservaId) {

        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Reserva com id " + reservaId + " não encontrado"));;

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

        return ingressoRepository.saveAll(ingressos).stream()
                .map(IngressoResponseDTO::from)
                .toList();
    }

    private static final int HORAS_MINIMAS_PARA_CANCELAR = 48;

    @Transactional
    public ReservaResponseDTO cancelar(Long reservaId) {

        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Reserva com id " + reservaId + " não encontrado"));;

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
}
