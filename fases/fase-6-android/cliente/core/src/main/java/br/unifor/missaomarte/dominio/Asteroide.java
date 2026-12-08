package br.unifor.missaomarte.dominio;

/** Obstáculo fixo: a nave perde uma vida se estiver na mesma posição. */
public class Asteroide implements ObjetoRenderizavel {

    private final Posicao posicao;

    public Asteroide(Posicao posicao) {
        this.posicao = posicao;
    }

    @Override public Posicao getPosicao() { return posicao; }
    @Override public char getSimbolo() { return '#'; }

    public boolean colideCom(Posicao outra) {
        return posicao.equals(outra);
    }
}
