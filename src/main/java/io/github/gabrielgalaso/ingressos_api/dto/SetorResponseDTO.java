package io.github.gabrielgalaso.ingressos_api.dto;

import io.github.gabrielgalaso.ingressos_api.entity.Setor;

import java.math.BigDecimal;

public record SetorResponseDTO(Long id, String nome, BigDecimal preco) {
    public static SetorResponseDTO from(Setor setor) {
        return new SetorResponseDTO(
                setor.getId(),
                setor.getNome(),
                setor.getPreco()
        );
    }
}
