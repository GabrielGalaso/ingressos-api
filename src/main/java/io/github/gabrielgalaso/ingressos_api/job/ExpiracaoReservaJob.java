package io.github.gabrielgalaso.ingressos_api.job;

import io.github.gabrielgalaso.ingressos_api.entity.Reserva;
import io.github.gabrielgalaso.ingressos_api.entity.StatusAssento;
import io.github.gabrielgalaso.ingressos_api.entity.StatusReserva;
import io.github.gabrielgalaso.ingressos_api.repository.ReservaRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiracaoReservaJob {

    private final ReservaRepository reservaRepository;

    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void expirarReservasVencidas() {
        List<Reserva> vencidas = reservaRepository.findByStatusAndExpiraEmBefore(StatusReserva.PENDENTE, LocalDateTime.now());

        for (Reserva reserva : vencidas) {
            reserva.setStatus(StatusReserva.EXPIRADA);
            reserva.getAssentos().forEach(a -> a.setStatus(StatusAssento.DISPONIVEL));
        }

        if (!vencidas.isEmpty()) {
            log.info("{} reserva(s) expirada(s)", vencidas.size());
        }
    }
}