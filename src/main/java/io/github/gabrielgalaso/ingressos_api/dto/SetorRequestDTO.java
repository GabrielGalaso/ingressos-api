package io.github.gabrielgalaso.ingressos_api.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record SetorRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        String nome,
        @NotNull(message = "O preço é obrigatório")
        @Positive(message = "O preço deve ser maior que zero")
        BigDecimal preco,
        @NotNull(message = "A quantidade de fileiras é obrigatória")
        @Min(value = 1, message = "O setor precisa ter pelo menos 1 fileira")
        @Max(value = 26, message = "O máximo é 26 fileiras (A a Z)")
        Integer fileiras,
        @Min(1) @Max(26)
        @NotNull(message = "A quantidade de assento é obrigatória")
        @Min(value = 1, message = "O assento precisa ter pelo menos 1 fileira")
        @Max(value = 50, message = "O máximo é 50 assentos")
        Integer assentosPorFileira
) {
}
