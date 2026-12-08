package br.unifor.missaomarte.dominio;

import java.util.Random;

/**
 * Obstáculo que anda uma casa por turno, sem sair do mapa.
 *
 * Como ele anda é decidido pelo MovimentoDoInimigo recebido (Strategy, Fase 7):
 * o aleatório de sempre ou o perseguidor. Sem movimento informado, é o aleatório,
 * igual às fases anteriores.
 */
public class Inimigo implements ObjetoRenderizavel {

    private Posicao posicao;
    private final MovimentoDoInimigo movimento;

    public Inimigo(Posicao posicao) {
        this(posicao, new MovimentoAleatorio());
    }

    public Inimigo(Posicao posicao, MovimentoDoInimigo movimento) {
        if (movimento == null) {
            throw new IllegalArgumentException("O inimigo precisa de um movimento.");
        }
        this.posicao = posicao;
        this.movimento = movimento;
    }

    @Override public Posicao getPosicao() { return posicao; }
    @Override public char getSimbolo() { return movimento.getSimbolo(); }

    public MovimentoDoInimigo getMovimento() { return movimento; }

    public boolean colideCom(Posicao outra) {
        return posicao.equals(outra);
    }

    /** Um turno do inimigo, sabendo onde a nave está (o perseguidor precisa disso). */
    public void mover(Random random, Mapa mapa, Posicao nave) {
        posicao = movimento.proximaPosicao(posicao, nave, mapa, random);
    }

    /**
     * Um turno sem informar a nave, como nas fases anteriores. Para o perseguidor
     * equivale a "a nave está aqui": ele não sai do lugar.
     */
    public void mover(Random random, Mapa mapa) {
        mover(random, mapa, posicao);
    }
}
