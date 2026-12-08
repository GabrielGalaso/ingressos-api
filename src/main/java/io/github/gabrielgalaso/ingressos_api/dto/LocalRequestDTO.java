package io.github.gabrielgalaso.ingressos_api.dto;

import jakarta.validation.constraints.NotBlank;


public record LocalRequestDTO(
    @NotBlank String nome,
    @NotBlank String endereco,
    @NotBlank String cidade
){}
