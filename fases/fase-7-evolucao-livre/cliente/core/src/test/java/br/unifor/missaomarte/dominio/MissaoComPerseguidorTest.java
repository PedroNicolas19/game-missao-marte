package br.unifor.missaomarte.dominio;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O perseguidor dentro da Missao: colisão, destruição da nave e o sorteio intocado. */
class MissaoComPerseguidorTest {

    /** Nave na plataforma, um passageiro longe (para a missão não terminar) e um perseguidor em (2,0). */
    private static Missao missaoComPerseguidor(Random random) {
        Missao missao = new Missao(new Nave("A-1", 5), new Mapa(5), 30, random);
        missao.adicionarPassageiro(new Astronauta("Ast. Maria", new Posicao(-5, -5)));
        missao.adicionarInimigo(new Inimigo(new Posicao(2, 0), new MovimentoPerseguidor()));
        return missao;
    }

    private static boolean temColisao(List<Evento> eventos) {
        return eventos.stream().anyMatch(e -> e.tipo() == TipoEvento.COLISAO);
    }

    @Test
    void alcancaANaveParadaEColide() {
        Missao missao = missaoComPerseguidor(new Random(1));
        assertFalse(temColisao(missao.embarcar()), "turno 1: anda para (1,0)");
        assertEquals(new Posicao(1, 0), missao.getInimigos().get(0).getPosicao());
        assertFalse(temColisao(missao.embarcar()), "turno 2: descansa");
        List<Evento> eventos = missao.embarcar();
        assertTrue(temColisao(eventos), "turno 3: chega na nave");
        assertEquals(2, missao.getNave().getVidas());
    }

    @Test
    void naveQueFicaParadaEmCimaDoPerseguidorEDestruida() {
        Missao missao = missaoComPerseguidor(new Random(1));
        missao.embarcar();
        missao.embarcar();
        missao.embarcar(); // colisão: 2 vidas
        missao.embarcar(); // descansa em cima da nave: 1 vida
        List<Evento> eventos = missao.embarcar();
        assertTrue(eventos.stream().anyMatch(e -> e.tipo() == TipoEvento.NAVE_DESTRUIDA));
        assertEquals(StatusMissao.FRACASSADA, missao.getStatus());
    }

    @Test
    void naveQueFogeNaoEAlcancada() {
        Missao missao = missaoComPerseguidor(new Random(1));
        for (int turno = 0; turno < 4; turno++) {
            assertFalse(temColisao(missao.mover(Direcao.ESQUERDA)), "turno " + turno);
        }
        assertEquals(new Posicao(-4, 0), missao.getNave().getPosicao());
    }

    @Test
    void osTurnosNaoConsomemOSorteio() {
        Random random = new Random(4);
        Missao missao = missaoComPerseguidor(random);
        missao.mover(Direcao.ESQUERDA);
        missao.mover(Direcao.CIMA);
        missao.embarcar();
        assertEquals(new Random(4).nextLong(), random.nextLong(), "nenhum sorteio durante os turnos");
    }
}
