package io.github.gabrielgalaso.ingressos_api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

// O cliente não vem mais aqui: ele sai do token de quem está logado
public record ReservaRequestDTO(
        @NotEmpty(message = "Escolha pelo menos um assento")
        @Size(max = 4, message = "Máximo de 4 assentos por reserva")
        List<Long> assentoIds
) {
}
