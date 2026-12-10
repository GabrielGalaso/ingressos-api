package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.AssentoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.SetorResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Assento;
import io.github.gabrielgalaso.ingressos_api.entity.StatusAssento;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.repository.AssentoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.SetorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AssentoService {
    private final SetorRepository setorRepository;
    private final AssentoRepository assentoRepository;

    public List<AssentoResponseDTO> listBySetor(Long setorId, StatusAssento status) {
        if (!setorRepository.existsById(setorId)) {
            throw new RecursoNaoEncontradoException("Setor com id " + setorId + " não encontrado");
        }

        List<Assento> assentos;
        if (status == null) {
            assentos = assentoRepository.findBySetorIdOrderByFilaAscNumeroAsc(setorId);
        } else {
            assentos = assentoRepository.findBySetorIdAndStatusOrderByFilaAscNumeroAsc(setorId, status);
        }

        return assentos.stream()
                .map(AssentoResponseDTO::from)
                .toList();
    }
    }

