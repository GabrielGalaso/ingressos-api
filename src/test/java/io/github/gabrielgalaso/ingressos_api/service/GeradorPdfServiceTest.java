package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.entity.*;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GeradorPdfServiceTest {

    @Test
    void deveGerarUmPdf() {
        Local local = new Local();
        local.setNome("Arena");
        local.setCidade("São Paulo");

        Evento evento = new Evento();
        evento.setNome("Show de Rock");
        evento.setDataHora(LocalDateTime.of(2027, 3, 10, 20, 0));
        evento.setLocal(local);

        Setor setor = new Setor();
        setor.setNome("Pista");
        setor.setEvento(evento);

        Assento assento = new Assento();
        assento.setFila("A");
        assento.setNumero(1);
        assento.setSetor(setor);

        Cliente cliente = new Cliente();
        cliente.setNome("Gabriel");

        Reserva reserva = new Reserva();
        reserva.setCliente(cliente);

        Ingresso ingresso = new Ingresso();
        ingresso.setCodigo("3f2b8c1e-0000-4000-8000-000000000001");
        ingresso.setAssento(assento);
        ingresso.setReserva(reserva);

        byte[] pdf = new GeradorPdfService().gerar(ingresso);

        assertTrue(new String(pdf, StandardCharsets.ISO_8859_1).startsWith("%PDF"));
    }
}