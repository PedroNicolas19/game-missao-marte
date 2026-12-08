package br.unifor.missaomarte.dominio;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovimentoPerseguidorTest {

    private final Mapa mapa = new Mapa(5);

    /** Falha se alguém sortear: o perseguidor não pode consumir o Random da partida. */
    private static final Random PROIBIDO = new Random() {
        @Override
        protected int next(int bits) {
            throw new AssertionError("o perseguidor não deve sortear");
        }
    };

    private static Posicao passo(MovimentoPerseguidor movimento, Posicao atual, Posicao nave, Mapa mapa) {
        return movimento.proximaPosicao(atual, nave, mapa, PROIBIDO);
    }

    @Test
    void andaPeloEixoEmQueEstaMaisLonge() {
        assertEquals(new Posicao(1, 0), passo(new MovimentoPerseguidor(), Posicao.ORIGEM, new Posicao(3, 1), mapa));
        assertEquals(new Posicao(0, -1), passo(new MovimentoPerseguidor(), Posicao.ORIGEM, new Posicao(1, -3), mapa));
        assertEquals(new Posicao(-1, 0), passo(new MovimentoPerseguidor(), Posicao.ORIGEM, new Posicao(-4, 0), mapa));
        assertEquals(new Posicao(0, 1), passo(new MovimentoPerseguidor(), Posicao.ORIGEM, new Posicao(0, 2), mapa));
    }

    @Test
    void noEmpateAndaNaHorizontal() {
        assertEquals(new Posicao(-1, 0), passo(new MovimentoPerseguidor(), Posicao.ORIGEM, new Posicao(-2, 2), mapa));
        assertEquals(new Posicao(1, 0), passo(new MovimentoPerseguidor(), Posicao.ORIGEM, new Posicao(1, -1), mapa));
    }

    @Test
    void andaUmTurnoSimUmNao() {
        MovimentoPerseguidor movimento = new MovimentoPerseguidor();
        Posicao nave = new Posicao(5, 0);
        Posicao p = Posicao.ORIGEM;
        p = passo(movimento, p, nave, mapa);
        assertEquals(new Posicao(1, 0), p, "1º turno: anda");
        p = passo(movimento, p, nave, mapa);
        assertEquals(new Posicao(1, 0), p, "2º turno: descansa");
        p = passo(movimento, p, nave, mapa);
        assertEquals(new Posicao(2, 0), p, "3º turno: anda");
        p = passo(movimento, p, nave, mapa);
        assertEquals(new Posicao(2, 0), p, "4º turno: descansa");
    }

    @Test
    void emCimaDaNaveFicaParadoEContinuaAlternando() {
        MovimentoPerseguidor movimento = new MovimentoPerseguidor();
        Posicao nave = new Posicao(2, 2);
        assertEquals(nave, passo(movimento, nave, nave, mapa), "turno de andar, mas já está na nave");
        assertEquals(new Posicao(1, 1), passo(movimento, new Posicao(1, 1), nave, mapa), "turno de descanso");
        assertEquals(new Posicao(2, 1), passo(movimento, new Posicao(1, 1), nave, mapa), "turno de andar de novo");
    }

    @Test
    void alcancaUmaNaveParadaEmNoMaximoODobroDaDistancia() {
        Posicao nave = new Posicao(-5, 5);
        Posicao p = new Posicao(5, -5);
        int distancia = Math.abs(nave.x() - p.x()) + Math.abs(nave.y() - p.y()); // 20 casas
        MovimentoPerseguidor movimento = new MovimentoPerseguidor();
        int turnos = 0;
        while (!p.equals(nave)) {
            p = passo(movimento, p, nave, mapa);
            turnos++;
            assertTrue(turnos <= 2 * distancia, "demorou demais");
        }
        assertEquals(2 * distancia - 1, turnos);
    }

    @Test
    void nuncaSaiDoMapaNemSorteia() {
        Mapa pequeno = new Mapa(2);
        Random naves = new Random(11); // sorteio só do teste, para mover a "nave"
        MovimentoPerseguidor movimento = new MovimentoPerseguidor();
        Posicao p = new Posicao(2, 2);
        for (int turno = 0; turno < 300; turno++) {
            Posicao nave = new Posicao(naves.nextInt(5) - 2, naves.nextInt(5) - 2);
            p = passo(movimento, p, nave, pequeno);
            assertTrue(pequeno.contem(p), "fora do mapa no turno " + turno);
        }
    }

    @Test
    void simboloProprio() {
        assertEquals('C', new MovimentoPerseguidor().getSimbolo());
    }
}
