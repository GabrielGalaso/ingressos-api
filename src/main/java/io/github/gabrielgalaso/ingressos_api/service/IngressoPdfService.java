package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoPdfResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Ingresso;
import io.github.gabrielgalaso.ingressos_api.entity.StatusIngresso;
import io.github.gabrielgalaso.ingressos_api.exception.AcessoNegadoException;
import io.github.gabrielgalaso.ingressos_api.exception.ConflitoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.exception.RegraNegocioException;
import io.github.gabrielgalaso.ingressos_api.repository.IngressoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngressoPdfService {

    private static final Duration VALIDADE_DO_LINK = Duration.ofMinutes(10);

    private final IngressoRepository ingressoRepository;
    private final GeradorPdfService geradorPdfService;
    private final ArmazenamentoPdfService armazenamentoPdfService;

    /** Chamado pelo consumidor da fila: gera o PDF, grava no S3 e marca o ingresso. */
    @Transactional
    public void gerarESalvar(String codigo) {
        Ingresso ingresso = buscar(codigo);

        if (ingresso.getStatus() != StatusIngresso.VALIDO) {
            log.info("Ingresso {} está {}: PDF não gerado", codigo, ingresso.getStatus());
            return;
        }

        armazenamentoPdfService.salvar(chave(codigo), geradorPdfService.gerar(ingresso));
        ingresso.setPdfGeradoEm(LocalDateTime.now()); // o JPA grava no fim da transação
    }

    /** Chamado pelo cliente: só devolve o link de um PDF que já existe. */
    public IngressoPdfResponseDTO buscarLink(String codigo, Long clienteId) {
        Ingresso ingresso = buscar(codigo);

        if (!ingresso.getReserva().getCliente().getId().equals(clienteId)) {
            throw new AcessoNegadoException("Este ingresso pertence a outro cliente");
        }

        if (ingresso.getStatus() != StatusIngresso.VALIDO) {
            throw new RegraNegocioException(
                    "Um ingresso com status " + ingresso.getStatus() + " não tem PDF");
        }

        if (ingresso.getPdfGeradoEm() == null) {
            throw new ConflitoException(
                    "O PDF deste ingresso ainda está sendo gerado. Tente de novo em alguns segundos");
        }

        return new IngressoPdfResponseDTO(
                armazenamentoPdfService.gerarLink(chave(codigo), VALIDADE_DO_LINK),
                VALIDADE_DO_LINK.toMinutes());
    }

    private Ingresso buscar(String codigo) {
        return ingressoRepository.findByCodigo(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ingresso com código " + codigo + " não encontrado"));
    }

    private static String chave(String codigo) {
        return "ingressos/" + codigo + ".pdf";
    }
}
