package io.github.gabrielgalaso.ingressos_api.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

/**
 * Quem fez a requisição, lido do token. O id é o "sub" e o perfil vem de "roles".
 */
public record UsuarioLogado(Long id, boolean admin) {

    public static UsuarioLogado from(Jwt jwt) {
        List<String> perfis = jwt.getClaimAsStringList("roles");
        boolean admin = perfis != null && perfis.contains("ADMIN");
        return new UsuarioLogado(Long.valueOf(jwt.getSubject()), admin);
    }

    /** O admin vê qualquer cliente; o cliente só vê a si mesmo. */
    public boolean podeAcessarCliente(Long clienteId) {
        return admin || id.equals(clienteId);
    }
}
