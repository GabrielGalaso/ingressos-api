package io.github.gabrielgalaso.ingressos_api.controller;

import io.github.gabrielgalaso.ingressos_api.dto.IngressoResponseDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaRequestDTO;
import io.github.gabrielgalaso.ingressos_api.dto.ReservaResponseDTO;
import io.github.gabrielgalaso.ingressos_api.exception.ErroResposta;
import io.github.gabrielgalaso.ingressos_api.service.ReservaService;
import io.github.gabrielgalaso.ingressos_api.security.UsuarioLogado;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Reservas", description = "Reserva, pagamento e cancelamento")
@RestController
@RequestMapping("/reservas")
@RequiredArgsConstructor
public class ReservaController {
    private final ReservaService reservaService;

    @Operation(summary = "Busca uma reserva por id")
    @ApiResponse(responseCode = "200", description = "Reserva encontrada")
    @ApiResponse(responseCode = "403", description = "Reserva de outro cliente",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Reserva não encontrada",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @GetMapping(path = "/{id}")
    public ResponseEntity<ReservaResponseDTO> findById(@PathVariable Long id,
                                                      @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(reservaService.findById(id, UsuarioLogado.from(jwt).id()));
    }

    @Operation(summary = "Reserva assentos por 10 minutos",
            description = "O cliente é quem está logado. Todos os assentos devem ser do mesmo evento. "
                    + "Limite de 4 por cliente em cada evento.")
    @ApiResponse(responseCode = "201", description = "Reserva criada com status PENDENTE")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Cliente ou assento não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "Assento indisponível ou reservado por outra pessoa no mesmo instante",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "422", description = "Regra de negócio violada (evento passado, eventos diferentes ou limite de 4)",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @PostMapping
    public ResponseEntity<ReservaResponseDTO> save(@RequestBody @Valid ReservaRequestDTO reservaRequestDTO,
                                                   @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return new ResponseEntity<>(reservaService.criar(UsuarioLogado.from(jwt).id(), reservaRequestDTO),
                HttpStatus.CREATED);
    }

    @Operation(summary = "Paga a reserva e emite os ingressos", description = "O pagamento é simulado.")
    @ApiResponse(responseCode = "201", description = "Reserva confirmada e ingressos emitidos")
    @ApiResponse(responseCode = "403", description = "Reserva de outro cliente",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Reserva não encontrada",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "422", description = "Reserva não está PENDENTE ou o prazo expirou",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @PostMapping(path = "/{id}/pagamento")
    public ResponseEntity<List<IngressoResponseDTO>> pagar(@PathVariable Long id,
                                                           @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservaService.pagar(id, UsuarioLogado.from(jwt).id()));
    }

    @Operation(summary = "Cancela a reserva",
            description = "PENDENTE cancela sempre. CONFIRMADA só até 48h antes do evento.")
    @ApiResponse(responseCode = "200", description = "Reserva cancelada e assentos liberados")
    @ApiResponse(responseCode = "403", description = "Reserva de outro cliente",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "404", description = "Reserva não encontrada",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "422", description = "Status não permite cancelar ou faltam menos de 48h",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @PostMapping(path = "/{id}/cancelamento")
    public ResponseEntity<ReservaResponseDTO> cancelar(@PathVariable Long id,
                                                       @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(reservaService.cancelar(id, UsuarioLogado.from(jwt).id()));
    }
}

