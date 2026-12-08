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
    void casaComFracaoFicaEntreAsDuasCasas() {
        assertEquals((geometria.xTela(0) + geometria.xTela(1)) / 2f, geometria.xTela(0.5f), 1e-4f);
        assertEquals(geometria.xTela(2), geometria.xTela(2f), 1e-4f, "sem fração dá o mesmo que a casa inteira");
    }

    @Test
    void yComFracaoTambemEhInvertido() {
        assertEquals((geometria.yTela(0) + geometria.yTela(1)) / 2f, geometria.yTela(0.5f), 1e-4f);
        assertTrue(geometria.yTela(-0.3f) > geometria.yTela(0f), "subindo (y menor) fica mais alto na tela");
        assertEquals(geometria.centroY(-2), geometria.centroY(-2f), 1e-4f);
    }

    @Test
    void ladoDoMapaInteiro() {
        assertEquals(11 * 46f, geometria.getLado());
    }
}
