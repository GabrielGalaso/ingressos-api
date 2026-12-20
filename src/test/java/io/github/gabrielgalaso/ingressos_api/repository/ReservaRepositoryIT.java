package io.github.gabrielgalaso.ingressos_api.repository;

import io.github.gabrielgalaso.ingressos_api.TestcontainersConfiguration;
import io.github.gabrielgalaso.ingressos_api.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ReservaRepositoryIT {

    @Autowired private LocalRepository localRepository;
    @Autowired private EventoRepository eventoRepository;
    @Autowired private SetorRepository setorRepository;
    @Autowired private AssentoRepository assentoRepository;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ReservaRepository reservaRepository;

    private Evento evento;
    private Setor setor;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        Local local = new Local();
        local.setNome("Arena Teste");
        local.setEndereco("Rua A, 1");
        local.setCidade("São Paulo");
        localRepository.save(local);

        evento = new Evento();
        evento.setNome("Show Teste");
        evento.setDescricao("Show para os testes");
        evento.setDataHora(LocalDateTime.now().plusDays(30));
        evento.setLocal(local);
        eventoRepository.save(evento);

        setor = new Setor();
        setor.setNome("Pista");
        setor.setPreco(new BigDecimal("100.00"));
        setor.setEvento(evento);
        setorRepository.save(setor);

        cliente = new Cliente();
        cliente.setNome("Cliente Teste");
        cliente.setEmail("teste@email.com");
        cliente.setCpf("52998224725");
        cliente.setSenha("hash-qualquer"); // a coluna agora é obrigatória
        clienteRepository.save(cliente);
    }

    @Test
    @DisplayName("O banco recusa dois assentos iguais no mesmo setor")
    void deveRecusarAssentoDuplicadoNoMesmoSetor() {
        assentoRepository.saveAndFlush(novoAssento(1));

        assertThatThrownBy(() -> assentoRepository.saveAndFlush(novoAssento(1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("O limite conta só reservas PENDENTE e CONFIRMADA")
    void deveContarSomenteReservasAtivas() {
        salvarReserva(StatusReserva.PENDENTE, 1);
        salvarReserva(StatusReserva.CONFIRMADA, 2);
        salvarReserva(StatusReserva.EXPIRADA, 3);
        salvarReserva(StatusReserva.CANCELADA, 4);

        long total = reservaRepository.contarAssentosDoClienteNoEvento(
                cliente.getId(), evento.getId(),
                List.of(StatusReserva.PENDENTE, StatusReserva.CONFIRMADA));

        assertThat(total).isEqualTo(2);
    }

    // ===== AJUDANTES =====
    private Assento novoAssento(int numero) {
        Assento assento = new Assento();
        assento.setFila("A");
        assento.setNumero(numero);
        assento.setStatus(StatusAssento.DISPONIVEL);
        assento.setSetor(setor);
        return assento;
    }

    private void salvarReserva(StatusReserva status, int numeroDoAssento) {
        Assento assento = assentoRepository.save(novoAssento(numeroDoAssento));

        Reserva reserva = new Reserva();
        reserva.setCliente(cliente);
        reserva.setEvento(evento);
        reserva.setAssentos(List.of(assento));
        reserva.setStatus(status);
        reserva.setValorTotal(new BigDecimal("100.00"));
        reserva.setCriadaEm(LocalDateTime.now());
        reserva.setExpiraEm(LocalDateTime.now().plusMinutes(10));
        reservaRepository.save(reserva);
    }
}