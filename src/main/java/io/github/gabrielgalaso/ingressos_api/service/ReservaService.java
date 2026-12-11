package io.github.gabrielgalaso.ingressos_api.service;


import io.github.gabrielgalaso.ingressos_api.dto.ClienteResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.*;
import io.github.gabrielgalaso.ingressos_api.exception.ConflitoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.exception.RegraNegocioException;
import io.github.gabrielgalaso.ingressos_api.repository.AssentoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import io.github.gabrielgalaso.ingressos_api.repository.ReservaRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservaService {

    private static final int LIMITE_POR_EVENTO = 4;
    private static final int MINUTOS_PARA_PAGAR = 10;

    private final ReservaRepository reservaRepository;
    private final ClienteRepository clienteRepository;
    private final AssentoRepository assentoRepository;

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
}
