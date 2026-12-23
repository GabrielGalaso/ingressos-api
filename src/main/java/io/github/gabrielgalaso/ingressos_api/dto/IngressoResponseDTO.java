package io.github.gabrielgalaso.ingressos_api.dto;

import io.github.gabrielgalaso.ingressos_api.entity.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record IngressoResponseDTO(
        String codigo,
        String evento,
        LocalDateTime dataHora,
        String setor,
        String assento,
        BigDecimal precoPago,
        StatusIngresso status,
        boolean pdfDisponivel
) {
    public static IngressoResponseDTO from(Ingresso ingresso) {
        Assento assento = ingresso.getAssento();
        Setor setor = assento.getSetor();
        Evento evento = setor.getEvento();

        return new IngressoResponseDTO(
                ingresso.getCodigo(),
                evento.getNome(),
                evento.getDataHora(),
                setor.getNome(),
                assento.getFila() + assento.getNumero(),
                ingresso.getPrecoPago(),
                ingresso.getStatus(),
                ingresso.getPdfGeradoEm() != null
        );
    }
}