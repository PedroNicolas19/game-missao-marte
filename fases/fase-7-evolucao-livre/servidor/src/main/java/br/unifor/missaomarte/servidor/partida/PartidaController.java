package br.unifor.missaomarte.servidor.partida;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * POST /api/partidas e GET /api/partidas/minhas (as duas exigem token).
 * O usuário vem sempre do token ("sub"), nunca do corpo nem da URL.
 */
@Tag(name = "Partidas", description = "Registro e histórico das partidas do jogador (exigem token)")
@SecurityRequirement(name = "bearer")
@RestController
@RequestMapping("/api/partidas")
public class PartidaController {

    private final ServicoPartidas servico;

    public PartidaController(ServicoPartidas servico) {
        this.servico = servico;
    }

    @Operation(summary = "Registra uma partida do jogador do token", description = "O usuário vem do token, nunca do corpo.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PartidaResposta registrar(@AuthenticationPrincipal Jwt token,
                                     @Valid @RequestBody PartidaRequisicao requisicao) {
        return servico.registrar(usuarioDo(token), requisicao);
    }

    @Operation(summary = "Histórico do jogador do token", description = "Mais recentes primeiro, paginado (tamanho de 1 a 50).")
    @GetMapping("/minhas")
    public List<PartidaResposta> minhas(
            @AuthenticationPrincipal Jwt token,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "A página não pode ser negativa.") int pagina,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "O tamanho deve estar entre 1 e 50.")
            @Max(value = 50, message = "O tamanho deve estar entre 1 e 50.") int tamanho) {
        return servico.historico(usuarioDo(token), pagina, tamanho);
    }

    private static Long usuarioDo(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
