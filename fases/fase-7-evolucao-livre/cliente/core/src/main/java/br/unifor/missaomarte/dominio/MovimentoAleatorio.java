package br.unifor.missaomarte.dominio;

import java.util.Random;

/**
 * O movimento de sempre (Fases 0 a 6): uma casa numa direção sorteada; se o
 * passo sairia do mapa, o inimigo fica onde está.
 *
 * É o mesmo código que ficava dentro do Inimigo, só mudou de lugar: a mesma
 * ordem de direções e um único sorteio por turno. Por isso a mesma semente
 * continua gerando a mesma partida.
 */
public class MovimentoAleatorio implements MovimentoDoInimigo {

    /** Ordem do sorteio igual à da Fase 0, para a mesma semente gerar o mesmo jogo. */
    private static final Direcao[] DIRECOES_SORTEADAS = {
            Direcao.DIREITA, Direcao.ESQUERDA, Direcao.BAIXO, Direcao.CIMA
    };

    @Override
    public Posicao proximaPosicao(Posicao atual, Posicao nave, Mapa mapa, Random random) {
        Direcao direcao = DIRECOES_SORTEADAS[random.nextInt(DIRECOES_SORTEADAS.length)];
        Posicao destino = atual.mover(direcao);
        return mapa.contem(destino) ? destino : atual;
    }

    @Override
    public char getSimbolo() {
        return 'X';
    }
}
