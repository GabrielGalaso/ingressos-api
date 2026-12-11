package io.github.gabrielgalaso.ingressos_api.service;

import io.github.gabrielgalaso.ingressos_api.dto.SetorRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.SetorResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.Assento;
import io.github.gabrielgalaso.ingressos_api.entity.Local;
import io.github.gabrielgalaso.ingressos_api.entity.Setor;
import io.github.gabrielgalaso.ingressos_api.entity.StatusAssento;
import io.github.gabrielgalaso.ingressos_api.exception.RecursoNaoEncontradoException;
import io.github.gabrielgalaso.ingressos_api.repository.AssentoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.EventoRepository;
import io.github.gabrielgalaso.ingressos_api.repository.SetorRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SetorService {
    private final SetorRepository setorRepository;
    private final EventoRepository eventoRepository;
    private final AssentoRepository assentoRepository;

    public SetorResponseDTO save(Long eventoId, SetorRequestDTO dto) {
        Local.Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento com id " + eventoId + " não encontrado"));

        Setor setor = new Setor();
        setor.setNome(dto.nome());
        setor.setPreco(dto.preco());
        setor.setEvento(evento);

        Setor salvo = setorRepository.save(setor);


        List<Assento> assentos = new ArrayList<>();
        for (int f = 0; f < dto.fileiras(); f++) {
            String fila = String.valueOf((char) ('A' + f));

            for (int n = 1; n <= dto.assentosPorFileira(); n++) {
                Assento assento = new Assento();
                assento.setSetor(salvo);
                assento.setFila(fila);
                assento.setNumero(n);
                assento.setStatus(StatusAssento.DISPONIVEL);
                assentos.add(assento);
            }
        }
        assentoRepository.saveAll(assentos);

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
