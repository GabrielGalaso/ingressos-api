package io.github.gabrielgalaso.ingressos_api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de Venda de Ingressos")
                        .version("1.0")
                        .description("Cadastro de eventos, reserva de assentos por 10 minutos, "
                                + "pagamento simulado e emissão de ingressos, "
                                + "com proteção contra venda dupla."));
    }
}