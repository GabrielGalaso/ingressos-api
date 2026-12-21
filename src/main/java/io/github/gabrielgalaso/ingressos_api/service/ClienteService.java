package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.ClienteRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ClienteResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Cliente;
import io.github.gabrielgalaso.ingressos_api.entity.Perfil;
import io.github.gabrielgalaso.ingressos_api.exception.AcessoNegadoException;
import io.github.gabrielgalaso.ingressos_api.exception.ConflitoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import io.github.gabrielgalaso.ingressos_api.security.UsuarioLogado;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;

    public ClienteResponseDTO save(ClienteRequestDTO dto) {
        if (clienteRepository.existsByEmail(dto.email())) {
            throw new ConflitoException("Já existe um cliente com o e-mail " + dto.email());
        }

        if (clienteRepository.existsByCpf(dto.cpf())) {
            throw new ConflitoException("Já existe um cliente com o CPF " + dto.cpf());
        }

        Cliente cliente = new Cliente();
        cliente.setNome(dto.nome());
        cliente.setEmail(dto.email());
        cliente.setCpf(dto.cpf());
        cliente.setSenha(passwordEncoder.encode(dto.senha()));
        cliente.setPerfil(Perfil.CLIENTE);

        Cliente salvo = clienteRepository.save(cliente);
        return ClienteResponseDTO.from(salvo);
    }

    public ClienteResponseDTO findById(Long id, UsuarioLogado usuario) {
        if (!usuario.podeAcessarCliente(id)) {
            throw new AcessoNegadoException("Você só pode ver os seus próprios dados");
        }

        return clienteRepository.findById(id)
                .map(ClienteResponseDTO::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente com id " + id + " não encontrado"));
    }
}
