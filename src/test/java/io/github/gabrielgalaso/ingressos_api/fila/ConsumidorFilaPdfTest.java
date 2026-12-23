package io.github.gabrielgalaso.ingressos_api.fila;

import io.github.gabrielgalaso.ingressos_api.service.IngressoPdfService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsumidorFilaPdfTest {

    @Mock private SqsClient sqs;
    @Mock private FilaPdf fila;
    @Mock private IngressoPdfService ingressoPdfService;

    @InjectMocks private ConsumidorFilaPdf consumidor;

    private final Message mensagem = Message.builder()
            .body("codigo-1")
            .receiptHandle("recibo-1")
            .build();

    @Test
    @DisplayName("Gerou o PDF: apaga a mensagem da fila")
    void deveApagarAMensagemQuandoDaCerto() {
        when(fila.url()).thenReturn("https://sqs/fila");

        consumidor.processar(mensagem);

        verify(ingressoPdfService).gerarESalvar("codigo-1");
        verify(sqs).deleteMessage(DeleteMessageRequest.builder()
                .queueUrl("https://sqs/fila")
                .receiptHandle("recibo-1")
                .build());
    }

    @Test
    @DisplayName("Deu erro: NÃO apaga, para a mensagem voltar para a fila")
    void naoDeveApagarAMensagemQuandoDaErro() {
        doThrow(new IllegalStateException("S3 fora do ar"))
                .when(ingressoPdfService).gerarESalvar("codigo-1");

        consumidor.processar(mensagem);

        verify(sqs, never()).deleteMessage(any(DeleteMessageRequest.class));
    }
}
