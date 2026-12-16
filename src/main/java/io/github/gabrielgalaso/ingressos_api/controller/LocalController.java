package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.LocalRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.LocalResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.LocalService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Locais")
@RestController
@RequestMapping("/locais")
@RequiredArgsConstructor
public class LocalController {
    private final LocalService localService;

    @GetMapping
    public ResponseEntity<List<LocalResponseDTO>> list(){
        return ResponseEntity.ok(localService.listAll());
    }

    @GetMapping(path = "/{id}")
    public ResponseEntity<LocalResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(localService.findById(id));
    }

    @ApiResponse(responseCode = "201", description = "Local criado")
    @PostMapping
    public ResponseEntity<LocalResponseDTO> save (@RequestBody @Valid LocalRequestDTO localRequestDTO){
        return new ResponseEntity<>(localService.save(localRequestDTO), HttpStatus.CREATED);
    }
}
