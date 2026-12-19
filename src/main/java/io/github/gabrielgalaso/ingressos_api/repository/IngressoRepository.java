package io.github.gabrielgalaso.ingressos_api.repository;

import io.github.gabrielgalaso.ingressos_api.entity.Ingresso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IngressoRepository extends JpaRepository<Ingresso, Long> {

    List<Ingresso> findByReservaClienteIdOrderByEmitidoEmDesc(Long clienteId);

    List<Ingresso> findByReservaId(Long reservaId);

    Optional<Ingresso> findByCodigo(String codigo);
}