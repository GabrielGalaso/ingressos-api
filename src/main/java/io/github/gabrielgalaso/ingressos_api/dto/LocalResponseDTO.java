package io.github.gabrielgalaso.ingressos_api.dto;

import io.github.gabrielgalaso.ingressos_api.entity.Local;

public record LocalResponseDTO(Long id, String nome, String endereco, String cidade) {

    public static LocalResponseDTO from(Local local) {
        return new LocalResponseDTO(
                local.getId(),
                local.getNome(),
                local.getEndereco(),
                local.getCidade()
        );
    }
}