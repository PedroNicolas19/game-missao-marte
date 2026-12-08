package br.unifor.missaomarte.servidor.autenticacao;

import java.time.Instant;

/**
 * Resposta do login.
 *
 * @param token    JWT a enviar no cabeçalho "Authorization: Bearer ..."
 * @param tipo     sempre "Bearer"
 * @param expiraEm quando o token deixa de valer
 * @param nome     nome do piloto como foi cadastrado (o login aceita outra caixa)
 */
public record TokenResposta(String token, String tipo, Instant expiraEm, String nome) {

    /** Sem o token. */
    @Override
    public String toString() {
        return "TokenResposta[tipo=" + tipo + ", expiraEm=" + expiraEm + ", nome=" + nome + "]";
    }
}
