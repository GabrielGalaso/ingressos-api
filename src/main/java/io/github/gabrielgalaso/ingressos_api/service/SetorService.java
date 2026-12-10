package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.SetorRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.SetorResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Evento;
import io.github.gabrielgalaso.ingressos_api.entity.Setor;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.repository.EventoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.SetorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SetorService {
    private final SetorRepository setorRepository;
    private final EventoRepository eventoRepository;

    public SetorResponseDTO save(Long eventoId, SetorRequestDTO dto) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento com id " + eventoId + " não encontrado"));

        Setor setor = new Setor();
        setor.setNome(dto.nome());
        setor.setPreco(dto.preco());
        setor.setEvento(evento);

        Setor salvo = setorRepository.save(setor);
        return SetorResponseDTO.from(salvo);
    }

    public List<SetorResponseDTO> listByEvento(Long eventoId) {
        if (!eventoRepository.existsById(eventoId)) {
            throw new RecursoNaoEncontradoException("Evento com id " + eventoId + " não encontrado");
        }

        return setorRepository.findByEventoId(eventoId).stream()
                .map(SetorResponseDTO::from)
                .toList();
    }
}
