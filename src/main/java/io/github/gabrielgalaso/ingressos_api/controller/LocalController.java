package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.LocalRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.LocalResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.LocalService;
import io.github.gabrielgalaso.ingressos_api.entity.Local;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/locais")
@RequiredArgsConstructor
public class LocalController {
    private final LocalService localService;

    @GetMapping
    public ResponseEntity<List<LocalResponseDTO>> list(){
        return ResponseEntity.ok(localService.listAll());
    }

    @PostMapping
    public ResponseEntity<LocalResponseDTO> save (@RequestBody @Valid LocalRequestDTO localRequestDTO){
        return new ResponseEntity<>(localService.save(localRequestDTO), HttpStatus.CREATED);
    }
}
