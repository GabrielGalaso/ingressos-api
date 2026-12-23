package io.github.gabrielgalaso.ingressos_api.fila;

import java.util.List;

/** Avisa que ingressos foram emitidos (pagamento confirmado). */
public record IngressosEmitidosEvent(List<String> codigos) {
}
