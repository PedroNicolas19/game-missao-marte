package br.unifor.missaomarte.gdx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Atraso de 0,28 s e intervalo de 0,14 s. */
class RepeticaoDeTeclaTest {

    private final RepeticaoDeTecla repeticao = new RepeticaoDeTecla();

    @Test
    void esperaOAtrasoAntesDaPrimeiraRepeticao() {
        repeticao.iniciar();

        assertFalse(repeticao.atualizar(0.27f));
        assertTrue(repeticao.atualizar(0.02f));
    }

    @Test
    void depoisRepeteACadaIntervalo() {
        repeticao.iniciar();
        repeticao.atualizar(0.28f);

        assertFalse(repeticao.atualizar(0.13f));
        assertTrue(repeticao.atualizar(0.02f));
        assertFalse(repeticao.atualizar(0.10f));
        assertTrue(repeticao.atualizar(0.05f));
    }

    @Test
    void noMaximoUmaRepeticaoPorChamada() {
        repeticao.iniciar();

        assertTrue(repeticao.atualizar(1.0f), "quadro longo: uma repetição só");
        assertFalse(repeticao.atualizar(0f), "não sobra repetição acumulada");
    }

    @Test
    void pararInterrompeEIniciarRecomecaDoAtraso() {
        repeticao.iniciar();
        repeticao.atualizar(0.28f);
        repeticao.parar();

        assertFalse(repeticao.atualizar(0.5f), "parada não repete");
        assertFalse(repeticao.isAtiva());

        repeticao.iniciar();
        assertFalse(repeticao.atualizar(0.2f), "recomeça esperando o atraso, e não o intervalo");
        assertTrue(repeticao.atualizar(0.1f));
    }

    @Test
    void semIniciarNuncaRepete() {
        assertFalse(repeticao.atualizar(10f));
    }
}
