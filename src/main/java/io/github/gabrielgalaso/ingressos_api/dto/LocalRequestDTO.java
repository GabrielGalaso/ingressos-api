package io.github.gabrielgalaso.ingressos_api.dto;

import jakarta.validation.constraints.NotBlank;


public record LocalRequestDTO(
    @NotBlank (message = "O nome é obrigatório") String nome,
    @NotBlank (message = "O endereco é obrigatório") String endereco,
    @NotBlank (message = "O cidade é obrigatório") String cidade
){}
