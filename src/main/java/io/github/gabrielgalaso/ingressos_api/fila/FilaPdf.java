package io.github.gabrielgalaso.ingressos_api.fila;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;

/** Descobre (uma vez só) o endereço da fila a partir do nome. */
@Component
public class FilaPdf {

    private final SqsClient sqs;
    private final String nome;
    private volatile String url;

    public FilaPdf(SqsClient sqs, @Value("${app.sqs.fila-pdf}") String nome) {
        this.sqs = sqs;
        this.nome = nome;
    }

    public String url() {
        if (url == null) {
            url = sqs.getQueueUrl(GetQueueUrlRequest.builder().queueName(nome).build()).queueUrl();
        }
        return url;
    }
}
