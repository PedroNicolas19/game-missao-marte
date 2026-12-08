package br.unifor.missaomarte.servidor.usuario;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** POST /api/usuarios: cadastro (rota pública). */
@Tag(name = "Usuários", description = "Cadastro de jogadores (rota pública)")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final ServicoUsuarios servico;

    public UsuarioController(ServicoUsuarios servico) {
        this.servico = servico;
    }

    @Operation(summary = "Cadastra um jogador", description = "Nome de 3 a 20 caracteres (letras, números, _ ou -), único sem diferenciar maiúsculas; senha de 8 a 72 bytes, guardada só como hash BCrypt.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResposta cadastrar(@Valid @RequestBody CadastroRequisicao requisicao) {
        return servico.cadastrar(requisicao);
    }
}
