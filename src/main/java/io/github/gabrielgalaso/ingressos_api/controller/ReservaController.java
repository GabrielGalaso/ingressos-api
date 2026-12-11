package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.ReservaRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.ReservaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reservas")
@RequiredArgsConstructor
public class ReservaController {
    private final ReservaService reservaService;


    @GetMapping(path = "/{id}")
    public ResponseEntity<ReservaResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(reservaService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ReservaResponseDTO> save (@RequestBody @Valid ReservaRequestDTO reservaRequestDTO){
        return new ResponseEntity<>(reservaService.criar(reservaRequestDTO), HttpStatus.CREATED);
    }
}
