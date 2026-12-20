package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.LoginRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.TokenResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.UsuarioLogadoDTO;
import io.github.gabrielgalaso.ingressos_api.exception.ErroResposta;
import io.github.gabrielgalaso.ingressos_api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticação")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Faz login e devolve um token JWT")
    @ApiResponse(responseCode = "200", description = "Login feito")
    @ApiResponse(responseCode = "401", description = "E-mail ou senha inválidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @PostMapping("/login")
    public ResponseEntity<TokenResponseDTO> login(@RequestBody @Valid LoginRequestDTO dto) {
        return ResponseEntity.ok(authService.login(dto));
    }

    @Operation(summary = "Mostra quem está logado, lendo o próprio token")
    @ApiResponse(responseCode = "200", description = "Token válido")
    @ApiResponse(responseCode = "401", description = "Sem token, token inválido ou expirado")
    @GetMapping("/eu")
    public ResponseEntity<UsuarioLogadoDTO> eu(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(new UsuarioLogadoDTO(
                Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("nome"),
                jwt.getClaimAsStringList("roles")));
    }
}
