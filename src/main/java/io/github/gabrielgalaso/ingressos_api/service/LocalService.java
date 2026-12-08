package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.LocalRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.LocalResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Local;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.repository.LocalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LocalService {
    private final LocalRepository localRepository;

    public List<LocalResponseDTO> listAll(){return localRepository.findAll().stream()
            .map(LocalResponseDTO::from)
            .toList();}


    public LocalResponseDTO findById(long id){
        return localRepository.findById(id)
                .map(LocalResponseDTO::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Local com id " + id + " não encontrado"));
    }

    public LocalResponseDTO save(LocalRequestDTO dto) {
        Local local = new Local();
        local.setNome(dto.nome());
        local.setEndereco(dto.endereco());
        local.setCidade(dto.cidade());

        Local salvo = localRepository.save(local);
        return LocalResponseDTO.from(salvo);
    }
}
