package br.unifor.missaomarte.servidor.usuario;

import br.unifor.missaomarte.servidor.seguranca.MaximoDeBytes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Corpo de POST /api/usuarios.
 *
 * @param nome  3 a 20 caracteres: letras sem acento, números, "_" e "-"
 * @param senha pelo menos 8 caracteres e no máximo 72 bytes (o BCrypt ignora o que passar disso)
 */
public record CadastroRequisicao(
        @NotNull(message = "O nome é obrigatório.")
        @Pattern(regexp = "[A-Za-z0-9_-]{3,20}",
                message = "O nome deve ter de 3 a 20 caracteres: letras, números, _ ou -.")
        String nome,

        @NotNull(message = "A senha é obrigatória.")
        @Size(min = 8, message = "A senha deve ter pelo menos 8 caracteres.")
        @MaximoDeBytes(value = 72, message = "A senha deve ter no máximo 72 bytes.")
        String senha) {

    /** Sem a senha: um log ou uma mensagem de erro que imprima a requisição não a expõe. */
    @Override
    public String toString() {
        return "CadastroRequisicao[nome=" + nome + ", senha=***]";
    }
}
