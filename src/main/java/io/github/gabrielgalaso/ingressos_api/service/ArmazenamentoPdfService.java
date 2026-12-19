package io.github.gabrielgalaso.ingressos_api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;

@Service
public class ArmazenamentoPdfService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final String bucket;

    public ArmazenamentoPdfService(S3Client s3Client, S3Presigner s3Presigner,
                                   @Value("${app.s3.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.bucket = bucket;
    }

    public void salvar(String chave, byte[] pdf) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .contentType("application/pdf")
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(pdf));
    }

    public String gerarLink(String chave, Duration validade) {
        GetObjectRequest objeto = GetObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .build();

        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(validade)
                .getObjectRequest(objeto)
                .build();

        return s3Presigner.presignGetObject(request).url().toExternalForm();
    }
}