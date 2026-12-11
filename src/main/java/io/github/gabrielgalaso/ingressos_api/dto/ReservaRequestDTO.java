package io.github.gabrielgalaso.ingressos_api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReservaRequestDTO(
        @NotNull(message = "O cliente é obrigatório")
        Long clienteId,
        @NotEmpty(message = "Escolha pelo menos um assento")
        @Size(max = 4, message = "Máximo de 4 assentos por reserva")
        List<Long> assentoIds
) {
}
