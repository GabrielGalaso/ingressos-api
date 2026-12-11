package io.github.gabrielgalaso.ingressos_api.controller;


import io.github.gabrielgalaso.ingressos_api.dto.ClienteRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ClienteResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.ClienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {
    private final ClienteService clienteService;

    @GetMapping(path = "/{id}")
    public ResponseEntity<ClienteResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(clienteService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ClienteResponseDTO> save (@RequestBody @Valid ClienteRequestDTO clienteRequestDTO){
        return new ResponseEntity<>(clienteService.save(clienteRequestDTO), HttpStatus.CREATED);
    }
}
