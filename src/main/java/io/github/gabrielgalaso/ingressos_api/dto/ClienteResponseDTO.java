package io.github.gabrielgalaso.ingressos_api.dto;

import io.github.gabrielgalaso.ingressos_api.entity.Cliente;

public record ClienteResponseDTO(Long id, String nome, String email) {
    public static ClienteResponseDTO from(Cliente cliente) {
        return new ClienteResponseDTO(
                cliente.getId(),
                cliente.getNome(),
                cliente.getEmail()
        );}
}
