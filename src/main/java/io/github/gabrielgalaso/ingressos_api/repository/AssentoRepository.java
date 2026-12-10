package io.github.gabrielgalaso.ingressos_api.repository;

import io.github.gabrielgalaso.ingressos_api.entity.Assento;
import io.github.gabrielgalaso.ingressos_api.entity.StatusAssento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssentoRepository extends JpaRepository<Assento, Long> {
    List<Assento> findBySetorIdOrderByFilaAscNumeroAsc(Long setorId);

    List<Assento> findBySetorIdAndStatusOrderByFilaAscNumeroAsc(Long setorId, StatusAssento status);
}
