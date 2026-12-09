package io.github.gabrielgalaso.ingressos_api.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record EventoRequestDTO(
        @NotBlank (message = "O nome é obrigatório") String nome,
        @NotBlank (message = "A descricao é obrigatório") String descricao,
        @NotNull(message = "A data e hora são obrigatórias")
        @Future(message = "A data do evento deve ser no futuro")
        LocalDateTime dataHora,
        @NotNull Long localId
        ) {}
