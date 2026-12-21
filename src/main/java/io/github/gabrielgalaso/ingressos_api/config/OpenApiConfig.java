package io.github.gabrielgalaso.ingressos_api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;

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
                                + "com proteção contra venda dupla. "
                                + "Faça login em POST /auth/login e cole o token em Authorize."))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }

    /**
     * Passa por todas as rotas do Swagger: as públicas perdem o cadeado,
     * e as protegidas ganham as respostas 401 e 403.
     */
    @Bean
    public OpenApiCustomizer respostasDeSeguranca() {
        return openApi -> openApi.getPaths().forEach((caminho, rota) ->
                rota.readOperationsMap().forEach((metodo, operacao) -> {
                    if (ehPublica(metodo, caminho)) {
                        operacao.setSecurity(new ArrayList<>()); // lista vazia = sem cadeado
                    } else {
                        operacao.getResponses().putIfAbsent("401",
                                erro("Token ausente, inválido ou expirado"));
                        operacao.getResponses().putIfAbsent("403",
                                erro("Sem permissão para este recurso"));
                    }
                }));
    }

    // Espelha as rotas públicas do SecurityConfig
    private static boolean ehPublica(PathItem.HttpMethod metodo, String caminho) {
        if (metodo == PathItem.HttpMethod.POST) {
            return caminho.equals("/auth/login") || caminho.equals("/clientes");
        }
        if (metodo == PathItem.HttpMethod.GET) {
            return caminho.startsWith("/eventos")
                    || caminho.startsWith("/locais")
                    || caminho.matches("/setores/[^/]+/assentos");
        }
        return false;
    }

    private static ApiResponse erro(String descricao) {
        return new ApiResponse()
                .description(descricao)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErroResposta"))));
    }
}
