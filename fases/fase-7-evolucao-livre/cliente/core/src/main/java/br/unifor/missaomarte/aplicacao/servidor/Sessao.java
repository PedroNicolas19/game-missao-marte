package br.unifor.missaomarte.aplicacao.servidor;

import java.util.Objects;

/**
 * Jogador conectado: o nome e o token devolvidos pelo login. Fica só na memória
 * (fechar o jogo desconecta) e nunca é gravada em arquivo.
 */
public record Sessao(String nome, String token) {

    public Sessao {
        Objects.requireNonNull(nome, "nome");
        Objects.requireNonNull(token, "token");
    }

    /** Sem o token: quem tem o token age em nome do jogador, então ele não pode ir para o log. */
    @Override
    public String toString() {
        return "Sessao[nome=" + nome + "]";
    }
}
