package io.github.gabrielgalaso.ingressos_api.dto;

public record TokenResponseDTO(String token, String tipo, long expiraEmSegundos) {
}
