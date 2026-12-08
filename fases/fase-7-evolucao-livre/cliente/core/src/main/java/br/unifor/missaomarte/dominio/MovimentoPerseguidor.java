package br.unifor.missaomarte.dominio;

import java.util.Random;

/**
 * Persegue a nave (modo Perseguição, Fase 7): anda uma casa em direção a ela,
 * pelo eixo em que está mais longe (no empate, na horizontal), em turnos
 * alternados: anda no 1º, 3º, 5º... e descansa nos outros.
 *
 * A meia velocidade é o equilíbrio do modo: andando em todo turno, o perseguidor
 * alcançaria a nave e bateria nela em todos os turnos seguintes. Assim, dá para
 * fugir, mas embarcar um passageiro (um turno parado) deixa ele chegar perto.
 *
 * Não sorteia nada: o Random da partida não é consumido, e a partida fica
 * previsível para o jogador e para os testes.
 */
public class MovimentoPerseguidor implements MovimentoDoInimigo {

    /** Verdadeiro no turno em que o perseguidor anda; alterna a cada turno. */
    private boolean andaNesteTurno = true;

    @Override
    public Posicao proximaPosicao(Posicao atual, Posicao nave, Mapa mapa, Random random) {
        boolean anda = andaNesteTurno;
        andaNesteTurno = !andaNesteTurno;
        if (!anda || atual.equals(nave)) {
            return atual; // descansando, ou já em cima da nave
        }
        Posicao destino = atual.mover(direcaoParaANave(atual, nave));
        return mapa.contem(destino) ? destino : atual;
    }

    /** Direção do passo: o eixo em que a distância é maior; no empate, a horizontal. As posições são diferentes. */
    static Direcao direcaoParaANave(Posicao atual, Posicao nave) {
        int dx = nave.x() - atual.x();
        int dy = nave.y() - atual.y();
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx > 0 ? Direcao.DIREITA : Direcao.ESQUERDA;
        }
        return dy > 0 ? Direcao.BAIXO : Direcao.CIMA;
    }

    @Override
    public char getSimbolo() {
        return 'C';
    }
}
