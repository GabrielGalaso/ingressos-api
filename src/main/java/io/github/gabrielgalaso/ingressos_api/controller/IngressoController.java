package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.IngressoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


@Tag(name = "Ingressos")
@RestController
@RequestMapping("/clientes/{clienteId}/ingressos")
@RequiredArgsConstructor
public class IngressoController {
    private final IngressoService ingressoService;

    @GetMapping
    public ResponseEntity<List<IngressoResponseDTO>> listByCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(ingressoService.listByCliente(clienteId));
    }
}
