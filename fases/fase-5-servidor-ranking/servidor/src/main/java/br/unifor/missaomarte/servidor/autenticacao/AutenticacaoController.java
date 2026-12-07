package br.unifor.missaomarte.servidor.autenticacao;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** POST /api/auth/login: troca nome e senha por um token (rota pública). */
@Tag(name = "Autenticação", description = "Login (rota pública)")
@RestController
@RequestMapping("/api/auth")
public class AutenticacaoController {

    private final ServicoAutenticacao servico;

    public AutenticacaoController(ServicoAutenticacao servico) {
        this.servico = servico;
    }

    @Operation(summary = "Entra e recebe um token", description = "Devolve um token JWT válido por 2 horas. Copie o valor de \"token\" e use o botão Authorize para chamar as rotas protegidas.")
    @PostMapping("/login")
    public TokenResposta entrar(@Valid @RequestBody LoginRequisicao requisicao) {
        return servico.entrar(requisicao);
    }
}
