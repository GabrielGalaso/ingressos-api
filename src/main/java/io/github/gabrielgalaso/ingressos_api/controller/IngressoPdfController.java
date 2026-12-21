package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoPdfResponseDTO;
import io.github.gabrielgalaso.ingressos_api.service.IngressoPdfService;
import io.github.gabrielgalaso.ingressos_api.security.UsuarioLogado;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Ingressos")
@RestController
@RequestMapping("/ingressos")
@RequiredArgsConstructor
public class IngressoPdfController {

    private final IngressoPdfService ingressoPdfService;

    @Operation(summary = "Gera o PDF do ingresso e devolve um link temporário")
    @PostMapping("/{codigo}/pdf")
    public ResponseEntity<IngressoPdfResponseDTO> gerarLink(@PathVariable String codigo,
                                                            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ingressoPdfService.gerarLink(codigo, UsuarioLogado.from(jwt).id()));
    }
}