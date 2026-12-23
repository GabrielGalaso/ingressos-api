package io.github.gabrielgalaso.ingressos_api.fila;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicadorFilaPdfTest {

    @Mock private SqsClient sqs;
    @Mock private FilaPdf fila;

    @Test
    @DisplayName("Com a fila ligada, manda uma mensagem por ingresso com o código no corpo")
    void deveMandarUmaMensagemPorIngresso() {
        when(fila.url()).thenReturn("https://sqs/fila");
        PublicadorFilaPdf publicador = new PublicadorFilaPdf(sqs, fila, true);

        publicador.aoEmitirIngressos(new IngressosEmitidosEvent(List.of("codigo-1", "codigo-2")));

        ArgumentCaptor<SendMessageRequest> mensagens = ArgumentCaptor.forClass(SendMessageRequest.class);
        verify(sqs, times(2)).sendMessage(mensagens.capture());
        assertThat(mensagens.getAllValues())
                .extracting(SendMessageRequest::messageBody)
                .containsExactly("codigo-1", "codigo-2");
        assertThat(mensagens.getValue().queueUrl()).isEqualTo("https://sqs/fila");
    }

    @Test
    @DisplayName("Com a fila desligada, não manda nada")
    void naoDeveMandarComAFilaDesligada() {
        PublicadorFilaPdf publicador = new PublicadorFilaPdf(sqs, fila, false);

        publicador.aoEmitirIngressos(new IngressosEmitidosEvent(List.of("codigo-1")));

        verify(sqs, never()).sendMessage(any(SendMessageRequest.class));
    }
}
