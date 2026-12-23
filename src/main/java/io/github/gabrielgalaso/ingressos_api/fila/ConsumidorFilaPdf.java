package io.github.gabrielgalaso.ingressos_api.fila;

import io.github.gabrielgalaso.ingressos_api.service.IngressoPdfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

/** Lê a fila e gera os PDFs em segundo plano. Só existe com SQS_HABILITADO=true. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.sqs.habilitado", havingValue = "true")
public class ConsumidorFilaPdf {

    private final SqsClient sqs;
    private final FilaPdf fila;
    private final IngressoPdfService ingressoPdfService;

    @Scheduled(fixedDelay = 1_000)
    public void consumir() {
        ReceiveMessageRequest pedido = ReceiveMessageRequest.builder()
                .queueUrl(fila.url())
                .maxNumberOfMessages(10)
                .waitTimeSeconds(20) // long polling: espera até 20 s por mensagens
                .build();

        for (Message mensagem : sqs.receiveMessage(pedido).messages()) {
            processar(mensagem);
        }
    }

    void processar(Message mensagem) {
        String codigo = mensagem.body();
        try {
            ingressoPdfService.gerarESalvar(codigo);
            // só apaga depois de dar certo
            sqs.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(fila.url())
                    .receiptHandle(mensagem.receiptHandle())
                    .build());
            log.info("PDF do ingresso {} gerado", codigo);
        } catch (Exception e) {
            // não apaga: a mensagem volta para a fila e é tentada de novo (até 3 vezes, depois vai para a DLQ)
            log.error("Falha ao gerar o PDF do ingresso {}. A mensagem volta para a fila.", codigo, e);
        }
    }
}
