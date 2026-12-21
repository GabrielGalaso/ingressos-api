package io.github.gabrielgalaso.ingressos_api;

import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.entity.Perfil;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import io.github.gabrielgalaso.ingressos_api.repository.LocalRepository;
import io.github.gabrielgalaso.ingressos_api.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
class SegurancaIT {

    private static final String LOCAL_JSON = """
            {"nome": "Arena", "endereco": "Rua A, 1", "cidade": "São Paulo"}
            """;

    @LocalServerPort private int porta;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private LocalRepository localRepository;
    @Autowired private TokenService tokenService;

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    private Cliente ana;
    private Cliente bruno;
    private String tokenDaAna;
    private String tokenDoAdmin;

    @BeforeEach
    void setUp() {
        ana = salvar("Ana", "ana.seg@email.com", "52998224725", Perfil.CLIENTE);
        bruno = salvar("Bruno", "bruno.seg@email.com", "11144477735", Perfil.CLIENTE);
        Cliente admin = salvar("Admin", "admin.seg@email.com", null, Perfil.ADMIN);

        tokenDaAna = tokenService.gerar(ana).token();
        tokenDoAdmin = tokenService.gerar(admin).token();
    }

    @AfterEach
    void limparBanco() {
        localRepository.deleteAll();
        clienteRepository.deleteAll();
    }

    @Test
    @DisplayName("Rotas públicas funcionam sem token")
    void deveLiberarRotasPublicas() throws Exception {
        assertThat(enviar("GET", "/eventos", null, null).statusCode()).isEqualTo(200);
        assertThat(enviar("GET", "/locais", null, null).statusCode()).isEqualTo(200);
        assertThat(enviar("GET", "/actuator/health", null, null).statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Rota protegida sem token dá 401 em JSON")
    void deveResponder401EmJsonSemToken() throws Exception {
        HttpResponse<String> resposta = enviar("POST", "/reservas", null, """
                {"assentoIds": [1]}
                """);

        assertThat(resposta.statusCode()).isEqualTo(401);
        assertThat(resposta.body()).contains("\"status\":401", "Faça login");
    }

    @Test
    @DisplayName("CLIENTE não cadastra local (403); ADMIN cadastra (201)")
    void deveDeixarSoOAdminCadastrarLocal() throws Exception {
        HttpResponse<String> doCliente = enviar("POST", "/locais", tokenDaAna, LOCAL_JSON);
        assertThat(doCliente.statusCode()).isEqualTo(403);
        assertThat(doCliente.body()).contains("\"status\":403");

        HttpResponse<String> doAdmin = enviar("POST", "/locais", tokenDoAdmin, LOCAL_JSON);
        assertThat(doAdmin.statusCode()).isEqualTo(201);
    }

    @Test
    @DisplayName("Cliente vê os próprios ingressos, mas não os de outro (403)")
    void deveImpedirVerIngressosDeOutroCliente() throws Exception {
        assertThat(enviar("GET", "/clientes/" + ana.getId() + "/ingressos", tokenDaAna, null).statusCode())
                .isEqualTo(200);

        HttpResponse<String> deOutro = enviar("GET", "/clientes/" + bruno.getId() + "/ingressos", tokenDaAna, null);
        assertThat(deOutro.statusCode()).isEqualTo(403);
        assertThat(deOutro.body()).contains("seus próprios ingressos");
    }

    @Test
    @DisplayName("JSON quebrado numa rota pública dá 400, e não 401")
    void deveResponder400ParaJsonQuebrado() throws Exception {
        HttpResponse<String> resposta = enviar("POST", "/clientes", null, "{ isso não é json");

        assertThat(resposta.statusCode()).isEqualTo(400);
    }

    // ===== AJUDANTES =====
    private HttpResponse<String> enviar(String metodo, String caminho, String token, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + porta + caminho))
                .method(metodo, json == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (json != null) {
            request.header("Content-Type", "application/json");
        }
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private Cliente salvar(String nome, String email, String cpf, Perfil perfil) {
        Cliente cliente = new Cliente();
        cliente.setNome(nome);
        cliente.setEmail(email);
        cliente.setCpf(cpf);
        cliente.setSenha("hash-qualquer");
        cliente.setPerfil(perfil);
        return clienteRepository.save(cliente);
    }
}
