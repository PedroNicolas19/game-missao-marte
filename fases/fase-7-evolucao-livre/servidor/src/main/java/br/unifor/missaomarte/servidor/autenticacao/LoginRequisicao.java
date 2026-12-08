package br.unifor.missaomarte.servidor.autenticacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corpo de POST /api/auth/login. Aqui não se repetem as regras do cadastro: um
 * nome fora do formato simplesmente não existe, e a resposta é o mesmo 401.
 */
public record LoginRequisicao(
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 100, message = "O nome é longo demais.")
        String nome,

        @NotBlank(message = "A senha é obrigatória.")
        @Size(max = 200, message = "A senha é longa demais.")
        String senha) {

    /** Sem a senha. */
    @Override
    public String toString() {
        return "LoginRequisicao[nome=" + nome + ", senha=***]";
    }
}
