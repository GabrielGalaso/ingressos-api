package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.LoginRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.TokenResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.exception.CredenciaisInvalidasException;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private ClienteRepository clienteRepository;
    @Mock private TokenService tokenService;

    // BCrypt de verdade, sem mock: o teste prova que o hash bate com a senha
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private AuthService authService;
    private Cliente ana;

    @BeforeEach
    void setUp() {
        authService = new AuthService(clienteRepository, passwordEncoder, tokenService);

        ana = new Cliente();
        ana.setId(1L);
        ana.setEmail("ana@email.com");
        ana.setSenha(passwordEncoder.encode("senha12345"));
    }

    @Test
    @DisplayName("Senha certa devolve o token")
    void deveDevolverTokenComSenhaCorreta() {
        TokenResponseDTO tokenEsperado = new TokenResponseDTO("abc.def.ghi", "Bearer", 3600);
        when(clienteRepository.findByEmail("ana@email.com")).thenReturn(Optional.of(ana));
        when(tokenService.gerar(ana)).thenReturn(tokenEsperado);

        TokenResponseDTO resposta = authService.login(new LoginRequestDTO("ana@email.com", "senha12345"));

        assertThat(resposta).isEqualTo(tokenEsperado);
    }

    @Test
    @DisplayName("Senha errada lança CredenciaisInvalidasException e não gera token")
    void deveRecusarSenhaErrada() {
        when(clienteRepository.findByEmail("ana@email.com")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> authService.login(new LoginRequestDTO("ana@email.com", "senhaErrada")))
                .isInstanceOf(CredenciaisInvalidasException.class);

        verify(tokenService, never()).gerar(any());
    }

    @Test
    @DisplayName("E-mail inexistente dá a mesma mensagem da senha errada")
    void deveRecusarEmailInexistenteComAMesmaMensagem() {
        when(clienteRepository.findByEmail("ninguem@email.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequestDTO("ninguem@email.com", "senha12345")))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos");
    }
}
