package io.github.gabrielgalaso.ingressos_api;

import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AuthIT {

    @LocalServerPort private int porta;
    @Autowired private ClienteRepository clienteRepository;

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    @AfterEach
    void limparBanco() {
        clienteRepository.deleteAll();
    }

    @Test
    @DisplayName("Cadastro guarda a senha como hash, e o login devolve um token")
    void deveCadastrarEFazerLogin() throws Exception {
        HttpResponse<String> cadastro = post("/clientes", """
                {"nome": "Ana", "email": "ana@email.com", "cpf": "52998224725", "senha": "senha12345"}
                """);
        assertThat(cadastro.statusCode()).isEqualTo(201);
        assertThat(cadastro.body()).doesNotContain("senha");

        String hash = clienteRepository.findByEmail("ana@email.com").orElseThrow().getSenha();
        assertThat(hash).startsWith("$2a$").isNotEqualTo("senha12345");

        HttpResponse<String> login = post("/auth/login", """
                {"email": "ana@email.com", "senha": "senha12345"}
                """);
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(login.body()).contains("\"token\"", "\"Bearer\"");
    }

    @Test
    @DisplayName("Senha errada no login dá 401")
    void deveRecusarSenhaErrada() throws Exception {
        post("/clientes", """
                {"nome": "Ana", "email": "ana@email.com", "cpf": "52998224725", "senha": "senha12345"}
                """);

        HttpResponse<String> login = post("/auth/login", """
                {"email": "ana@email.com", "senha": "senhaErrada"}
                """);

        assertThat(login.statusCode()).isEqualTo(401);
        assertThat(login.body()).contains("E-mail ou senha inválidos");
    }

    @Test
    @DisplayName("/auth/eu sem token dá 401 e com token devolve o próprio usuário")
    void deveExigirTokenNoAuthEu() throws Exception {
        assertThat(get("/auth/eu", null).statusCode()).isEqualTo(401);
        assertThat(get("/auth/eu", "token.qualquer.inventado").statusCode()).isEqualTo(401);

        post("/clientes", """
                {"nome": "Ana", "email": "ana@email.com", "cpf": "52998224725", "senha": "senha12345"}
                """);
        String corpoLogin = post("/auth/login", """
                {"email": "ana@email.com", "senha": "senha12345"}
                """).body();
        String token = corpoLogin.split("\"token\":\"")[1].split("\"")[0];

        HttpResponse<String> eu = get("/auth/eu", token);

        assertThat(eu.statusCode()).isEqualTo(200);
        assertThat(eu.body()).contains("\"nome\":\"Ana\"", "CLIENTE");
    }

    // ===== AJUDANTES =====
    private HttpResponse<String> post(String caminho, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String caminho, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + porta + caminho))
                .GET();
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
