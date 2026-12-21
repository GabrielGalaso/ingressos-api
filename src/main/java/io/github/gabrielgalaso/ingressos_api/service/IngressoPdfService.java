package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoPdfResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Ingresso;
import io.github.gabrielgalaso.ingressos_api.entity.StatusIngresso;
import io.github.gabrielgalaso.ingressos_api.exception.AcessoNegadoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.exception.RegraNegocioException;
import io.github.gabrielgalaso.ingressos_api.repository.IngressoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class IngressoPdfService {

    private static final Duration VALIDADE_DO_LINK = Duration.ofMinutes(10);

    private final IngressoRepository ingressoRepository;
    private final GeradorPdfService geradorPdfService;
    private final ArmazenamentoPdfService armazenamentoPdfService;

    public IngressoPdfResponseDTO gerarLink(String codigo, Long clienteId) {
        Ingresso ingresso = ingressoRepository.findByCodigo(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ingresso com código " + codigo + " não encontrado"));

        if (!ingresso.getReserva().getCliente().getId().equals(clienteId)) {
            throw new AcessoNegadoException("Este ingresso pertence a outro cliente");
        }

        if (ingresso.getStatus() != StatusIngresso.VALIDO) {
            throw new RegraNegocioException(
                    "Não é possível gerar o PDF de um ingresso com status " + ingresso.getStatus());
        }

        String chave = "ingressos/" + codigo + ".pdf";
        armazenamentoPdfService.salvar(chave, geradorPdfService.gerar(ingresso));

        return new IngressoPdfResponseDTO(
                armazenamentoPdfService.gerarLink(chave, VALIDADE_DO_LINK),
                VALIDADE_DO_LINK.toMinutes());
    }
}