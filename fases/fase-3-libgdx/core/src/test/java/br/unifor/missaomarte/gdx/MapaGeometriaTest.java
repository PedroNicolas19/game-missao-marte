package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Mapa;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mapa de -5 a 5, borda esquerda em x = 30, borda de baixo em y = 47 e casas de 46 px. */
class MapaGeometriaTest {

    private final MapaGeometria geometria = new MapaGeometria(new Mapa(5), 30f, 47f, 46f);

    @Test
    void xCresceParaADireita() {
        assertEquals(30f, geometria.xTela(-5), "primeira coluna na borda esquerda");
        assertEquals(30f + 5 * 46f, geometria.xTela(0));
        assertEquals(30f + 10 * 46f, geometria.xTela(5));
    }

    @Test
    void yDoJogoInvertidoNaTela() {
        assertEquals(47f, geometria.yTela(5), "maior y do jogo fica embaixo");
        assertEquals(47f + 10 * 46f, geometria.yTela(-5), "menor y do jogo fica no topo");
        assertTrue(geometria.yTela(-1) > geometria.yTela(0), "CIMA (y - 1) aparece mais alto na tela");
    }

    @Test
    void centroDaCelula() {
        assertEquals(30f + 5 * 46f + 23f, geometria.centroX(0));
        assertEquals(47f + 5 * 46f + 23f, geometria.centroY(0));
    }

    @Test
    void ladoDoMapaInteiro() {
        assertEquals(11 * 46f, geometria.getLado());
    }
}
