package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.EventoRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.EventoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.EventoService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Eventos")
@RestController
@RequestMapping("/eventos")
@RequiredArgsConstructor
public class EventoController {

    private final EventoService eventoService;

    @GetMapping
    public ResponseEntity<List<EventoResponseDTO>> list(){
        return ResponseEntity.ok(eventoService.listAll());
    }

    @GetMapping(path = "/{id}")
    public ResponseEntity<EventoResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(eventoService.findById(id));
    }

    @ApiResponse(responseCode = "201", description = "Evento criado")
    @PostMapping
    public ResponseEntity<EventoResponseDTO> save (@RequestBody @Valid EventoRequestDTO eventoRequestDTO){
        return new ResponseEntity<>(eventoService.save(eventoRequestDTO), HttpStatus.CREATED);
    }
}
