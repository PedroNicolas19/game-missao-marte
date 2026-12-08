package br.unifor.missaomarte.aplicacao.servidor;

import java.util.Objects;

/**
 * Resultado de uma chamada ao servidor: um valor OU uma mensagem de erro pronta
 * para mostrar ao jogador. "Não autorizado" é um erro à parte porque muda o modo
 * do jogo: a sessão expirou e o jogo volta ao modo convidado.
 */
public final class Resposta<T> {

    private enum Tipo { SUCESSO, ERRO, NAO_AUTORIZADO }

    private final Tipo tipo;
    private final T valor;
    private final String mensagem;

    private Resposta(Tipo tipo, T valor, String mensagem) {
        this.tipo = tipo;
        this.valor = valor;
        this.mensagem = mensagem;
    }

    public static <T> Resposta<T> sucesso(T valor) {
        return new Resposta<>(Tipo.SUCESSO, Objects.requireNonNull(valor, "valor"), null);
    }

    public static <T> Resposta<T> erro(String mensagem) {
        return new Resposta<>(Tipo.ERRO, null, Objects.requireNonNull(mensagem, "mensagem"));
    }

    public static <T> Resposta<T> naoAutorizado(String mensagem) {
        return new Resposta<>(Tipo.NAO_AUTORIZADO, null, Objects.requireNonNull(mensagem, "mensagem"));
    }

    public boolean isSucesso() { return tipo == Tipo.SUCESSO; }

    public boolean isNaoAutorizado() { return tipo == Tipo.NAO_AUTORIZADO; }

    /** @throws IllegalStateException se a resposta é um erro */
    public T getValor() {
        if (!isSucesso()) {
            throw new IllegalStateException("Resposta de erro não tem valor: " + mensagem);
        }
        return valor;
    }

    /** @return a mensagem de erro, ou null no sucesso */
    public String getMensagem() { return mensagem; }

    @Override
    public String toString() {
        return isSucesso() ? "Resposta[sucesso]" : "Resposta[" + tipo + ": " + mensagem + "]";
    }
}
