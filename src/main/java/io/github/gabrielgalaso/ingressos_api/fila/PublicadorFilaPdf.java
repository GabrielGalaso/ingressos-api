package io.github.gabrielgalaso.ingressos_api.fila;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

/** Coloca na fila um pedido de PDF para cada ingresso emitido. */
@Slf4j
@Component
public class PublicadorFilaPdf {

    private final SqsClient sqs;
    private final FilaPdf fila;
    private final boolean habilitado;

    public PublicadorFilaPdf(SqsClient sqs, FilaPdf fila,
                             @Value("${app.sqs.habilitado}") boolean habilitado) {
        this.sqs = sqs;
        this.fila = fila;
        this.habilitado = habilitado;
    }

    // Só roda DEPOIS do commit: o consumidor nunca recebe um código que ainda não está no banco
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoEmitirIngressos(IngressosEmitidosEvent evento) {
        if (!habilitado) {
            log.info("Fila desligada (SQS_HABILITADO=false): PDFs de {} não serão gerados", evento.codigos());
            return;
        }

        for (String codigo : evento.codigos()) {
            try {
                sqs.sendMessage(SendMessageRequest.builder()
                        .queueUrl(fila.url())
                        .messageBody(codigo)
                        .build());
                log.info("Ingresso {} enviado para a fila de PDF", codigo);
            } catch (Exception e) {
                // o pagamento já foi confirmado: só registra, não desfaz a compra
                log.error("Não foi possível enviar o ingresso {} para a fila", codigo, e);
            }
        }
    }
}
