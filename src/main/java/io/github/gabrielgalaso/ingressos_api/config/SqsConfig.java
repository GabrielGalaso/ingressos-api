package io.github.gabrielgalaso.ingressos_api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
public class SqsConfig {

    @Bean
    public SqsClient sqsClient(@Value("${app.s3.region}") String regiao) {
        return SqsClient.builder().region(Region.of(regiao)).build();
    }
}
