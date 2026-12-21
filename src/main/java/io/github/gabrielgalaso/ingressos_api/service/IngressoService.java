package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.exception.AcessoNegadoException;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.repository.ClienteRepository;
import io.github.gabrielgalaso.ingressos_api.repository.IngressoRepository;
import io.github.gabrielgalaso.ingressos_api.security.UsuarioLogado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IngressoService {

    private final IngressoRepository ingressoRepository;
    private final ClienteRepository clienteRepository;

    public List<IngressoResponseDTO> listByCliente(Long clienteId, UsuarioLogado usuario) {
        if (!usuario.podeAcessarCliente(clienteId)) {
            throw new AcessoNegadoException("Você só pode ver os seus próprios ingressos");
        }

        if (!clienteRepository.existsById(clienteId)) {
            throw new RecursoNaoEncontradoException("Cliente com id " + clienteId + " não encontrado");
        }

        return ingressoRepository.findByReservaClienteIdOrderByEmitidoEmDesc(clienteId).stream()
                .map(IngressoResponseDTO::from)
                .toList();
    }
}