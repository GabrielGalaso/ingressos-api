package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoPdfResponseDTO;
import io.github.gabrielgalaso.ingressos_api.exception.ErroResposta;
import io.github.gabrielgalaso.ingressos_api.service.IngressoPdfService;
import io.github.gabrielgalaso.ingressos_api.security.UsuarioLogado;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Ingressos")
@RestController
@RequestMapping("/ingressos")
@RequiredArgsConstructor
public class IngressoPdfController {

    private final IngressoPdfService ingressoPdfService;

    @Operation(summary = "Devolve um link temporário (10 min) para baixar o PDF do ingresso",
            description = "O PDF é gerado em segundo plano pela fila depois do pagamento. "
                    + "Enquanto não fica pronto, a resposta é 409.")
    @ApiResponse(responseCode = "200", description = "Link gerado")
    @ApiResponse(responseCode = "409", description = "O PDF ainda está sendo gerado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @GetMapping("/{codigo}/pdf")
    public ResponseEntity<IngressoPdfResponseDTO> buscarLink(@PathVariable String codigo,
                                                             @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ingressoPdfService.buscarLink(codigo, UsuarioLogado.from(jwt).id()));
    }
}