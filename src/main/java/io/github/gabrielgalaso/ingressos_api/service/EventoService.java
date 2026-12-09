package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.EventoRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.EventoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Evento;

import io.github.gabrielgalaso.ingressos_api.entity.Local;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.repository.EventoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.LocalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventoService {
    private final EventoRepository eventoRepository;
    private final LocalRepository localRepository;

    public List<EventoResponseDTO> listAll(){return eventoRepository.findAll().stream()
            .map(EventoResponseDTO::from)
            .toList();}


    public EventoResponseDTO findById(long id){
        return eventoRepository.findById(id)
                .map(EventoResponseDTO::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento com id " + id + " não encontrado"));
    }

    public EventoResponseDTO save(EventoRequestDTO dto) {
        Evento evento = new Evento();
        evento.setNome(dto.nome());
        evento.setDescricao(dto.descricao());
        evento.setDataHora(dto.dataHora());

        Local local = localRepository.findById(dto.localId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Local com id " + dto.localId() + " não encontrado"));

        evento.setLocal(local);

        Evento salvo = eventoRepository.save(evento);
        return EventoResponseDTO.from(salvo);
    }
}
