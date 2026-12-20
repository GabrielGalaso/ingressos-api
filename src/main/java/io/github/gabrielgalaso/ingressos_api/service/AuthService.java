package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.LoginRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.TokenResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.exception.CredenciaisInvalidasException;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public TokenResponseDTO login(LoginRequestDTO dto) {
        Cliente cliente = clienteRepository.findByEmail(dto.email())
                .filter(c -> passwordEncoder.matches(dto.senha(), c.getSenha()))
                .orElseThrow(CredenciaisInvalidasException::new);

        return tokenService.gerar(cliente);
    }
}
