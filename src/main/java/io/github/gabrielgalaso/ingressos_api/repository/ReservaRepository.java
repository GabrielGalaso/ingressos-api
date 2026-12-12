package io.github.gabrielgalaso.ingressos_api.repository;

import io.github.gabrielgalaso.ingressos_api.entity.Reserva;
import io.github.gabrielgalaso.ingressos_api.entity.StatusReserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    @Query("""
            SELECT COUNT(a) FROM Reserva r
            JOIN r.assentos a
            WHERE r.cliente.id = :clienteId
              AND r.evento.id = :eventoId
              AND r.status IN :status
            """)
    long contarAssentosDoClienteNoEvento(@Param("clienteId") Long clienteId,
                                         @Param("eventoId") Long eventoId,
                                         @Param("status") List<StatusReserva> status);

    List<Reserva> findByStatusAndExpiraEmBefore(StatusReserva status, LocalDateTime agora);


}
