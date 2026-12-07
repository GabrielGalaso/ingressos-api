package io.github.gabrielgalaso.ingressos_api.repository;

import io.github.gabrielgalaso.ingressos_api.entity.Local;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalRepository extends JpaRepository<Local, Long> {
}
