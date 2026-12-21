package io.github.gabrielgalaso.ingressos_api.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rotas -> rotas
                        // Públicas: qualquer pessoa, sem token
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/clientes").permitAll()
                        .requestMatchers(HttpMethod.GET, "/eventos/**", "/locais/**", "/setores/*/assentos").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/error").permitAll()

                        // Só ADMIN: montar o catálogo
                        .requestMatchers(HttpMethod.POST, "/locais", "/eventos", "/eventos/*/setores").hasRole("ADMIN")

                        // Só CLIENTE: comprar
                        .requestMatchers("/reservas/**", "/ingressos/*/pdf").hasRole("CLIENTE")

                        // Todo o resto: precisa estar logado (o service confere se é o dono)
                        .anyRequest().authenticated())
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(naoAutenticado())
                        .accessDeniedHandler(semPermissao()))
                .oauth2ResourceServer(recurso -> recurso
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(naoAutenticado())
                        .accessDeniedHandler(semPermissao()));

        return http.build();
    }

    // 401: não sabemos quem é (sem token, token falso ou vencido)
    private AuthenticationEntryPoint naoAutenticado() {
        return (requisicao, resposta, excecao) ->
                escreverErro(resposta, 401, "Token ausente, inválido ou expirado. Faça login.");
    }

    // 403: sabemos quem é, mas o perfil não pode
    private AccessDeniedHandler semPermissao() {
        return (requisicao, resposta, excecao) ->
                escreverErro(resposta, 403, "Você não tem permissão para acessar este recurso");
    }

    // Mesmo formato do GlobalExceptionHandler: {status, mensagem, erros}
    private static void escreverErro(HttpServletResponse resposta, int status, String mensagem) throws IOException {
        resposta.setStatus(status);
        resposta.setContentType("application/json");
        resposta.setCharacterEncoding("UTF-8");
        resposta.getWriter().write(
                "{\"status\":" + status + ",\"mensagem\":\"" + mensagem + "\",\"erros\":[]}");
    }
}
