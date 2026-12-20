package io.github.gabrielgalaso.ingressos_api.dto;

import java.util.List;

public record UsuarioLogadoDTO(Long id, String nome, List<String> perfis) {
}
