package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoPdfResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.entity.Ingresso;
import io.github.gabrielgalaso.ingressos_api.entity.Reserva;
import io.github.gabrielgalaso.ingressos_api.entity.StatusIngresso;
import io.github.gabrielgalaso.ingressos_api.exception.AcessoNegadoException;
import io.github.gabrielgalaso.ingressos_api.exception.ConflitoException;
import io.github.gabrielgalaso.ingressos_api.repository.IngressoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngressoPdfServiceTest {

    private static final String CODIGO = "3f2b8c1e-0000-4000-8000-000000000001";

    @Mock private IngressoRepository ingressoRepository;
    @Mock private GeradorPdfService geradorPdfService;
    @Mock private ArmazenamentoPdfService armazenamentoPdfService;

    @InjectMocks private IngressoPdfService ingressoPdfService;

    @Test
    @DisplayName("Consumidor: ingresso VALIDO gera o PDF, grava no S3 e marca pdfGeradoEm")
    void deveGerarESalvarPdf() {
        Ingresso ingresso = ingresso(1L, StatusIngresso.VALIDO);
        byte[] pdf = {1, 2, 3};
        when(ingressoRepository.findByCodigo(CODIGO)).thenReturn(Optional.of(ingresso));
        when(geradorPdfService.gerar(ingresso)).thenReturn(pdf);

        ingressoPdfService.gerarESalvar(CODIGO);

        verify(armazenamentoPdfService).salvar("ingressos/" + CODIGO + ".pdf", pdf);
        assertThat(ingresso.getPdfGeradoEm()).isNotNull();
    }

    @Test
    @DisplayName("Consumidor: ingresso CANCELADO não gera PDF")
    void naoDeveGerarPdfDeIngressoCancelado() {
        Ingresso ingresso = ingresso(1L, StatusIngresso.CANCELADO);
        when(ingressoRepository.findByCodigo(CODIGO)).thenReturn(Optional.of(ingresso));

        ingressoPdfService.gerarESalvar(CODIGO);

        verify(armazenamentoPdfService, never()).salvar(anyString(), any());
        assertThat(ingresso.getPdfGeradoEm()).isNull();
    }

    @Test
    @DisplayName("Cliente: PDF ainda não gerado dá ConflitoException (409)")
    void deveAvisarQueOPdfAindaEstaSendoGerado() {
        when(ingressoRepository.findByCodigo(CODIGO)).thenReturn(Optional.of(ingresso(1L, StatusIngresso.VALIDO)));

        assertThatThrownBy(() -> ingressoPdfService.buscarLink(CODIGO, 1L))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("sendo gerado");
    }

    @Test
    @DisplayName("Cliente: ingresso de outro cliente dá AcessoNegadoException (403)")
    void deveImpedirLinkDeIngressoDeOutroCliente() {
        when(ingressoRepository.findByCodigo(CODIGO)).thenReturn(Optional.of(ingresso(1L, StatusIngresso.VALIDO)));

        assertThatThrownBy(() -> ingressoPdfService.buscarLink(CODIGO, 2L))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    @DisplayName("Cliente: PDF pronto devolve o link de 10 minutos, sem gerar de novo")
    void deveDevolverLinkQuandoOPdfEstaPronto() {
        Ingresso ingresso = ingresso(1L, StatusIngresso.VALIDO);
        ingresso.setPdfGeradoEm(LocalDateTime.now());
        when(ingressoRepository.findByCodigo(CODIGO)).thenReturn(Optional.of(ingresso));
        when(armazenamentoPdfService.gerarLink("ingressos/" + CODIGO + ".pdf", Duration.ofMinutes(10)))
                .thenReturn("https://link-assinado");

        IngressoPdfResponseDTO resposta = ingressoPdfService.buscarLink(CODIGO, 1L);

        assertThat(resposta.url()).isEqualTo("https://link-assinado");
        assertThat(resposta.validadeEmMinutos()).isEqualTo(10);
        verify(geradorPdfService, never()).gerar(any());
    }

    private Ingresso ingresso(Long clienteId, StatusIngresso status) {
        Cliente dono = new Cliente();
        dono.setId(clienteId);

        Reserva reserva = new Reserva();
        reserva.setCliente(dono);

        Ingresso ingresso = new Ingresso();
        ingresso.setCodigo(CODIGO);
        ingresso.setReserva(reserva);
        ingresso.setStatus(status);
        return ingresso;
    }
}
