package io.github.gabrielgalaso.ingressos_api.dto;

import io.github.gabrielgalaso.ingressos_api.entity.Assento;

import io.github.gabrielgalaso.ingressos_api.entity.StatusAssento;


public record AssentoResponseDTO(Long id, String codigo, StatusAssento status) {
    public static AssentoResponseDTO from(Assento assento) {
        return new AssentoResponseDTO(
                assento.getId(),
                assento.getFila() + assento.getNumero(),
                assento.getStatus()
        );
    }
}
