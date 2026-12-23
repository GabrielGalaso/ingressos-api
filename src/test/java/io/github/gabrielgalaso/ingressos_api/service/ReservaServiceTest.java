package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.*;
import io.github.gabrielgalaso.ingressos_api.exception.AcessoNegadoException;
import io.github.gabrielgalaso.ingressos_api.exception.ConflitoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.exception.RegraNegocioException;
import io.github.gabrielgalaso.ingressos_api.fila.IngressosEmitidosEvent;
import io.github.gabrielgalaso.ingressos_api.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    private static final List<StatusReserva> STATUS_QUE_CONTAM =
            List.of(StatusReserva.PENDENTE, StatusReserva.CONFIRMADA);

    @Mock private ReservaRepository reservaRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private AssentoRepository assentoRepository;
    @Mock private IngressoRepository ingressoRepository;
    @Mock private ApplicationEventPublisher eventos;

    @InjectMocks private ReservaService reservaService;

    private Cliente cliente;
    private Evento show;

    @BeforeEach
    void setUp() {
        cliente = new Cliente();
        cliente.setId(1L);
        show = criarEvento(1L, LocalDateTime.now().plusDays(30));
    }

    @Test
    @DisplayName("Regra 1: cliente inexistente lança RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoClienteNaoExiste() {
        ReservaRequestDTO dto = new ReservaRequestDTO(List.of(1L));
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservaService.criar(99L, dto))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Regra 2: assento inexistente lança RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoAssentoNaoExiste() {
        // pede 2 assentos, mas o banco só acha 1
        ReservaRequestDTO dto = new ReservaRequestDTO(List.of(1L, 2L));
        Assento a1 = criarAssento(1L, show);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(assentoRepository.findAllById(dto.assentoIds())).thenReturn(List.of(a1));

        assertThatThrownBy(() -> reservaService.criar(1L, dto))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("assentos");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Regra 3: assentos de eventos diferentes lançam RegraNegocioException")
    void deveLancarExcecaoQuandoAssentosSaoDeEventosDiferentes() {
        ReservaRequestDTO dto = new ReservaRequestDTO(List.of(1L, 2L));
        Evento outroShow = criarEvento(2L, LocalDateTime.now().plusDays(30));
        Assento a1 = criarAssento(1L, show);
        Assento a2 = criarAssento(2L, outroShow);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(assentoRepository.findAllById(dto.assentoIds())).thenReturn(List.of(a1, a2));

        assertThatThrownBy(() -> reservaService.criar(1L, dto))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("mesmo evento");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Regra 4: evento que já aconteceu lança RegraNegocioException")
    void deveLancarExcecaoQuandoEventoJaAconteceu() {
        ReservaRequestDTO dto = new ReservaRequestDTO(List.of(1L));
        Evento showPassado = criarEvento(3L, LocalDateTime.now().minusDays(1));
        Assento a1 = criarAssento(1L, showPassado);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(assentoRepository.findAllById(dto.assentoIds())).thenReturn(List.of(a1));

        assertThatThrownBy(() -> reservaService.criar(1L, dto))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já aconteceu");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Regra 5: assento indisponível lança ConflitoException")
    void deveLancarExcecaoQuandoAssentoIndisponivel() {
        ReservaRequestDTO dto = new ReservaRequestDTO(List.of(1L, 2L));
        Assento a1 = criarAssento(1L, show);
        Assento a2 = criarAssento(2L, show);
        a2.setStatus(StatusAssento.VENDIDO);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(assentoRepository.findAllById(dto.assentoIds())).thenReturn(List.of(a1, a2));

        assertThatThrownBy(() -> reservaService.criar(1L, dto))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("A2");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Regra 6: passar de 4 ingressos no evento lança RegraNegocioException")
    void deveLancarExcecaoQuandoPassaDoLimitePorEvento() {
        // já tem 3 e pede mais 2 = 5
        ReservaRequestDTO dto = new ReservaRequestDTO(List.of(1L, 2L));
        Assento a1 = criarAssento(1L, show);
        Assento a2 = criarAssento(2L, show);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(assentoRepository.findAllById(dto.assentoIds())).thenReturn(List.of(a1, a2));
        when(reservaRepository.contarAssentosDoClienteNoEvento(1L, 1L, STATUS_QUE_CONTAM)).thenReturn(3L);

        assertThatThrownBy(() -> reservaService.criar(1L, dto))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Limite de 4");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Caminho feliz: cria a reserva PENDENTE e marca os assentos como RESERVADO")
    void deveCriarReservaQuandoTodasAsRegrasPassam() {
        // já tem 2 e pede mais 2 = 4, exatamente no limite
        ReservaRequestDTO dto = new ReservaRequestDTO(List.of(1L, 2L));
        Assento a1 = criarAssento(1L, show);
        Assento a2 = criarAssento(2L, show);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(assentoRepository.findAllById(dto.assentoIds())).thenReturn(List.of(a1, a2));
        when(reservaRepository.contarAssentosDoClienteNoEvento(1L, 1L, STATUS_QUE_CONTAM)).thenReturn(2L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ReservaResponseDTO resposta = reservaService.criar(1L, dto);

        assertThat(resposta.status()).isEqualTo(StatusReserva.PENDENTE);
        assertThat(resposta.valorTotal()).isEqualByComparingTo("200.00");
        assertThat(resposta.assentos()).hasSize(2);
        assertThat(a1.getStatus()).isEqualTo(StatusAssento.RESERVADO);
        assertThat(a2.getStatus()).isEqualTo(StatusAssento.RESERVADO);
        verify(reservaRepository).save(any(Reserva.class));
    }

    @Test
    @DisplayName("Pagar a reserva de outro cliente lança AcessoNegadoException")
    void deveImpedirPagarReservaDeOutroCliente() {
        Reserva reservaDaAna = reservaDoCliente(1L);
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reservaDaAna));

        // o cliente 2 tenta pagar a reserva do cliente 1
        assertThatThrownBy(() -> reservaService.pagar(10L, 2L))
                .isInstanceOf(AcessoNegadoException.class);

        assertThat(reservaDaAna.getStatus()).isEqualTo(StatusReserva.PENDENTE);
        verify(ingressoRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("Cancelar a reserva de outro cliente lança AcessoNegadoException")
    void deveImpedirCancelarReservaDeOutroCliente() {
        Reserva reservaDaAna = reservaDoCliente(1L);
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reservaDaAna));

        assertThatThrownBy(() -> reservaService.cancelar(10L, 2L))
                .isInstanceOf(AcessoNegadoException.class);

        assertThat(reservaDaAna.getStatus()).isEqualTo(StatusReserva.PENDENTE);
    }

    @Test
    @DisplayName("Pagar confirma a reserva e publica o evento com os códigos, para a fila gerar os PDFs")
    void devePublicarEventoAoPagar() {
        Reserva reserva = reservaDoCliente(1L);
        reserva.setExpiraEm(LocalDateTime.now().plusMinutes(5));
        reserva.setAssentos(new ArrayList<>(List.of(criarAssento(1L, show), criarAssento(2L, show))));
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(ingressoRepository.saveAll(anyList())).thenAnswer(chamada -> chamada.getArgument(0));

        List<IngressoResponseDTO> ingressos = reservaService.pagar(10L, 1L);

        ArgumentCaptor<IngressosEmitidosEvent> evento = ArgumentCaptor.forClass(IngressosEmitidosEvent.class);
        verify(eventos).publishEvent(evento.capture());
        assertThat(evento.getValue().codigos())
                .hasSize(2)
                .containsExactlyElementsOf(ingressos.stream().map(IngressoResponseDTO::codigo).toList());
        assertThat(reserva.getStatus()).isEqualTo(StatusReserva.CONFIRMADA);
        assertThat(ingressos).allSatisfy(i -> assertThat(i.pdfDisponivel()).isFalse());
    }

    // ===== AJUDANTES =====
    private Reserva reservaDoCliente(Long clienteId) {
        Cliente dono = new Cliente();
        dono.setId(clienteId);

        Reserva reserva = new Reserva();
        reserva.setId(10L);
        reserva.setCliente(dono);
        reserva.setStatus(StatusReserva.PENDENTE);
        return reserva;
    }

    private Evento criarEvento(Long id, LocalDateTime dataHora) {
        Evento evento = new Evento();
        evento.setId(id);
        evento.setNome("Evento " + id);
        evento.setDataHora(dataHora);
        return evento;
    }

    private Assento criarAssento(Long id, Evento evento) {
        Setor setor = new Setor();
        setor.setEvento(evento);
        setor.setPreco(new BigDecimal("100.00"));

        Assento assento = new Assento();
        assento.setId(id);
        assento.setFila("A");
        assento.setNumero(id.intValue());
        assento.setStatus(StatusAssento.DISPONIVEL);
        assento.setSetor(setor);
        return assento;
    }
}