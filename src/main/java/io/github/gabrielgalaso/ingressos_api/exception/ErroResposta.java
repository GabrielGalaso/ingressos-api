package io.github.gabrielgalaso.ingressos_api.exception;

import java.util.List;

public record ErroResposta(int status, String mensagem, List<ErroCampo> erros) {

}
