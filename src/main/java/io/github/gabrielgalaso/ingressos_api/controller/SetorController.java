package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.SetorRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.SetorResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.SetorService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Setores")
@RestController
@RequestMapping("/eventos/{eventoId}/setores")
@RequiredArgsConstructor
public class SetorController {

    private final SetorService setorService;

    @ApiResponse(responseCode = "201", description = "Setor criado com os assentos")
    @PostMapping
    public ResponseEntity<SetorResponseDTO> save(@PathVariable Long eventoId,
                                                 @RequestBody @Valid SetorRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setorService.save(eventoId, dto));
    }

    @GetMapping
    public ResponseEntity<List<SetorResponseDTO>> listByEvento(@PathVariable Long eventoId) {
        return ResponseEntity.ok(setorService.listByEvento(eventoId));
    }
}
