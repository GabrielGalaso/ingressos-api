package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.config.JwtConfig;
import io.github.gabrielgalaso.ingressos_api.dto.TokenResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.entity.Perfil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceTest {

    private final JwtConfig config = new JwtConfig();
    private final SecretKey chave = config.jwtSecretKey("chave-de-teste-com-mais-de-32-caracteres");
    private final TokenService tokenService = new TokenService(config.jwtEncoder(chave), 60);
    private final JwtDecoder decoder = config.jwtDecoder(chave);

    @Test
    @DisplayName("O token gerado é aceito pelo decoder e carrega id, nome e perfil")
    void deveGerarTokenQueODecoderAceita() {
        TokenResponseDTO resposta = tokenService.gerar(cliente());

        Jwt jwt = decoder.decode(resposta.token());

        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("nome")).isEqualTo("Ana");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CLIENTE");
        assertThat(resposta.tipo()).isEqualTo("Bearer");
        assertThat(resposta.expiraEmSegundos()).isEqualTo(3600);
    }

    @Test
    @DisplayName("Token assinado com outra chave é recusado")
    void deveRecusarTokenDeOutraChave() {
        SecretKey outraChave = config.jwtSecretKey("uma-chave-diferente-tambem-com-32-caracteres");
        TokenService falsificador = new TokenService(config.jwtEncoder(outraChave), 60);

        String tokenFalso = falsificador.gerar(cliente()).token();

        assertThatThrownBy(() -> decoder.decode(tokenFalso))
                .isInstanceOf(JwtException.class);
    }

    private Cliente cliente() {
        Cliente cliente = new Cliente();
        cliente.setId(7L);
        cliente.setNome("Ana");
        cliente.setPerfil(Perfil.CLIENTE);
        return cliente;
    }
}
