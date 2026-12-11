package io.github.gabrielgalaso.ingressos_api.dto;

import io.github.gabrielgalaso.ingressos_api.entity.Evento;
import io.github.gabrielgalaso.ingressos_api.entity.Local;

import java.time.LocalDateTime;

public record EventoResponseDTO(Long id, String nome, String descricao, LocalDateTime dataHora, LocalResponseDTO local) {
    public static EventoResponseDTO from(Evento evento) {
        return new EventoResponseDTO(
                evento.getId(),
                evento.getNome(),
                evento.getDescricao(),
                evento.getDataHora(),
                LocalResponseDTO.from(evento.getLocal())
        );
    }
}
