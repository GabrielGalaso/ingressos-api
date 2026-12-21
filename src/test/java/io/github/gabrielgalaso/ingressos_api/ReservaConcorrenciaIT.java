package io.github.gabrielgalaso.ingressos_api;

import io.github.gabrielgalaso.ingressos_api.entity.*;
import io.github.gabrielgalaso.ingressos_api.repository.*;
import io.github.gabrielgalaso.ingressos_api.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ReservaConcorrenciaIT { // SEM @Transactional, de propósito

    @LocalServerPort private int porta;

    @Autowired private LocalRepository localRepository;
    @Autowired private EventoRepository eventoRepository;
    @Autowired private SetorRepository setorRepository;
    @Autowired private AssentoRepository assentoRepository;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ReservaRepository reservaRepository;
    @Autowired private TokenService tokenService;

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    private Cliente ana;
    private Cliente bruno;
    private Assento assento;

    @BeforeEach
    void setUp() {
        Local local = new Local();
        local.setNome("Arena Teste");
        local.setEndereco("Rua A, 1");
        local.setCidade("São Paulo");
        localRepository.save(local);

        Evento evento = new Evento();
        evento.setNome("Show Teste");
        evento.setDescricao("Show para os testes");
        evento.setDataHora(LocalDateTime.now().plusDays(30));
        evento.setLocal(local);
        eventoRepository.save(evento);

        Setor setor = new Setor();
        setor.setNome("Pista");
        setor.setPreco(new BigDecimal("100.00"));
        setor.setEvento(evento);
        setorRepository.save(setor);

        assento = new Assento();
        assento.setFila("A");
        assento.setNumero(1);
        assento.setStatus(StatusAssento.DISPONIVEL);
        assento.setSetor(setor);
        assento = assentoRepository.save(assento);

        ana = salvarCliente("Ana", "ana@email.com", "52998224725");
        bruno = salvarCliente("Bruno", "bruno@email.com", "11144477735");
    }

    @AfterEach // sem rollback automático, a limpeza é na mão: filhos antes dos pais
    void limparBanco() {
        reservaRepository.deleteAll();
        assentoRepository.deleteAll();
        setorRepository.deleteAll();
        eventoRepository.deleteAll();
        localRepository.deleteAll();
        clienteRepository.deleteAll();
    }

    @RepeatedTest(10)
    @DisplayName("Duas reservas simultâneas no mesmo assento: uma 201, outra 409")
    void deveAceitarSomenteUmaDasReservasSimultaneas() {
        // dispara as duas SEM esperar a resposta da primeira
        CompletableFuture<HttpResponse<String>> pedidoDaAna = reservar(ana);
        CompletableFuture<HttpResponse<String>> pedidoDoBruno = reservar(bruno);

        // join() espera cada resposta chegar
        List<Integer> status = List.of(
                pedidoDaAna.join().statusCode(),
                pedidoDoBruno.join().statusCode());

        assertThat(status).containsExactlyInAnyOrder(201, 409);
        assertThat(reservaRepository.count()).isEqualTo(1);
        assertThat(assentoRepository.findById(assento.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusAssento.RESERVADO);
    }

    @Test
    @DisplayName("O @Version recusa quem tenta salvar uma cópia desatualizada do assento")
    void deveRecusarAssentoComVersaoDesatualizada() {
        // duas pessoas leram o mesmo assento, ainda DISPONIVEL
        Assento copiaDaAna = assentoRepository.findById(assento.getId()).orElseThrow();
        Assento copiaDoBruno = assentoRepository.findById(assento.getId()).orElseThrow();

        copiaDaAna.setStatus(StatusAssento.RESERVADO);
        assentoRepository.saveAndFlush(copiaDaAna); // a versão sobe no banco

        copiaDoBruno.setStatus(StatusAssento.RESERVADO);
        assertThatThrownBy(() -> assentoRepository.saveAndFlush(copiaDoBruno))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }

    // ===== AJUDANTES =====
    private CompletableFuture<HttpResponse<String>> reservar(Cliente cliente) {
        // o cliente não vai mais no corpo: ele sai do token
        String json = """
                {"assentoIds": [%d]}
                """.formatted(assento.getId());
        String token = tokenService.gerar(cliente).token();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + porta + "/reservas"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
    }

    private Cliente salvarCliente(String nome, String email, String cpf) {
        Cliente cliente = new Cliente();
        cliente.setNome(nome);
        cliente.setEmail(email);
        cliente.setCpf(cpf);
        cliente.setSenha("hash-qualquer"); // a coluna agora é obrigatória
        return clienteRepository.save(cliente);
    }
}