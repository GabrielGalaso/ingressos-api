package io.github.gabrielgalaso.ingressos_api.config;

import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.entity.Perfil;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminInicializadorTest {

    @Mock private ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    @DisplayName("Cria o admin com perfil ADMIN e senha em hash quando ele não existe")
    void deveCriarAdmin() {
        when(clienteRepository.existsByEmail("admin@teste.com")).thenReturn(false);

        inicializador("admin@teste.com", "admin12345").run(null);

        ArgumentCaptor<Cliente> salvo = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(salvo.capture());
        assertThat(salvo.getValue().getPerfil()).isEqualTo(Perfil.ADMIN);
        assertThat(salvo.getValue().getCpf()).isNull();
        assertThat(passwordEncoder.matches("admin12345", salvo.getValue().getSenha())).isTrue();
    }

    @Test
    @DisplayName("Não cria de novo se o e-mail já existe")
    void naoDeveDuplicarAdmin() {
        when(clienteRepository.existsByEmail("admin@teste.com")).thenReturn(true);

        inicializador("admin@teste.com", "admin12345").run(null);

        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Não faz nada se as variáveis não foram definidas")
    void naoDeveCriarSemConfiguracao() {
        inicializador("", "").run(null);

        verify(clienteRepository, never()).existsByEmail(any());
        verify(clienteRepository, never()).save(any());
    }

    private AdminInicializador inicializador(String email, String senha) {
        return new AdminInicializador(clienteRepository, passwordEncoder, email, senha);
    }
}
