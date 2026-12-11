package io.github.gabrielgalaso.ingressos_api.repository;

import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    boolean existsByEmail(String email);
    boolean existsByCpf(String cpf);
}
