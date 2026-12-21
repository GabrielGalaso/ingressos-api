package io.github.gabrielgalaso.ingressos_api.config;

import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.entity.Perfil;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o administrador quando a API sobe, se ADMIN_EMAIL e ADMIN_SENHA estiverem definidos
 * e ainda não existir ninguém com esse e-mail.
 */
@Slf4j
@Component
public class AdminInicializador implements ApplicationRunner {

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String senha;

    public AdminInicializador(ClienteRepository clienteRepository,
                              PasswordEncoder passwordEncoder,
                              @Value("${app.admin.email}") String email,
                              @Value("${app.admin.senha}") String senha) {
        this.clienteRepository = clienteRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || senha.isBlank()) {
            log.info("ADMIN_EMAIL ou ADMIN_SENHA não definidos: nenhum admin foi criado");
            return;
        }

        if (clienteRepository.existsByEmail(email)) {
            log.info("Admin {} já existe", email);
            return;
        }

        Cliente admin = new Cliente();
        admin.setNome("Administrador");
        admin.setEmail(email);
        admin.setSenha(passwordEncoder.encode(senha));
        admin.setPerfil(Perfil.ADMIN);
        clienteRepository.save(admin);

        log.info("Admin {} criado", email);
    }
}
