package io.github.gabrielgalaso.ingressos_api.controller;


import io.github.gabrielgalaso.ingressos_api.dto.ClienteRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ClienteResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.ClienteService;
import io.github.gabrielgalaso.ingressos_api.security.UsuarioLogado;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Clientes")
@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {
    private final ClienteService clienteService;

    @GetMapping(path = "/{id}")
    public ResponseEntity<ClienteResponseDTO> findById(@PathVariable Long id,
                                                       @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(clienteService.findById(id, UsuarioLogado.from(jwt)));
    }

    @ApiResponse(responseCode = "201", description = "Cliente criado")
    @PostMapping
    public ResponseEntity<ClienteResponseDTO> save (@RequestBody @Valid ClienteRequestDTO clienteRequestDTO){
        return new ResponseEntity<>(clienteService.save(clienteRequestDTO), HttpStatus.CREATED);
    }
}
