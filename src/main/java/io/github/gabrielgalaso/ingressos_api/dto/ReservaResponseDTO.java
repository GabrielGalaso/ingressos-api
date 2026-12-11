package io.github.gabrielgalaso.ingressos_api.dto;

import io.github.gabrielgalaso.ingressos_api.entity.Reserva;
import io.github.gabrielgalaso.ingressos_api.entity.StatusReserva;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReservaResponseDTO(Long id,
                                 String evento,
                                 StatusReserva status,
                                 BigDecimal valorTotal,
                                 LocalDateTime expiraEm,
                                 List<AssentoResponseDTO> assentos){

    public static ReservaResponseDTO from(Reserva reserva) {
        return new ReservaResponseDTO(
                reserva.getId(),
                reserva.getEvento().getNome(),
                reserva.getStatus(),
                reserva.getValorTotal(),
                reserva.getExpiraEm(),
                reserva.getAssentos().stream().map(AssentoResponseDTO::from).toList()
        );
    }
}
