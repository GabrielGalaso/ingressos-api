package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.AssentoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.entity.StatusAssento;
import io.github.gabrielgalaso.ingressos_api.service.AssentoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Assentos")
@RestController
@RequestMapping("/setores/{setorId}/assentos")
@RequiredArgsConstructor
public class AssentoController {
    private final AssentoService assentoService;

    @GetMapping
    public ResponseEntity<List<AssentoResponseDTO>> listBySetor(@PathVariable Long setorId, @RequestParam(required = false) StatusAssento status) {
        return ResponseEntity.ok(assentoService.listBySetor(setorId, status));
    }
}
