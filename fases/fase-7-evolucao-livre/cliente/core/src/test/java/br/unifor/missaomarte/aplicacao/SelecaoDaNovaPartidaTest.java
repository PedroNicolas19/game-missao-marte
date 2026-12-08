package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Dificuldade;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SelecaoDaNovaPartidaTest {

    @Test
    void comecaNoMedioENoClassico() {
        SelecaoDaNovaPartida selecao = new SelecaoDaNovaPartida();
        assertEquals(Dificuldade.MEDIO, selecao.getDificuldade());
        assertEquals(ModoDeJogo.CLASSICO, selecao.getModo());
    }

    @Test
    void dificuldadeGiraNosDoisSentidos() {
        SelecaoDaNovaPartida selecao = new SelecaoDaNovaPartida();
        selecao.proximaDificuldade();
        assertEquals(Dificuldade.DIFICIL, selecao.getDificuldade());
        selecao.proximaDificuldade();
        assertEquals(Dificuldade.FACIL, selecao.getDificuldade());
        selecao.dificuldadeAnterior();
        assertEquals(Dificuldade.DIFICIL, selecao.getDificuldade());
    }

    @Test
    void modoGiraNosDoisSentidos() {
        SelecaoDaNovaPartida selecao = new SelecaoDaNovaPartida();
        selecao.proximoModo();
        assertEquals(ModoDeJogo.PERSEGUICAO, selecao.getModo());
        selecao.proximoModo();
        assertEquals(ModoDeJogo.CLASSICO, selecao.getModo());
        selecao.modoAnterior();
        assertEquals(ModoDeJogo.PERSEGUICAO, selecao.getModo());
    }

    @Test
    void asDuasEscolhasSaoIndependentes() {
        SelecaoDaNovaPartida selecao = new SelecaoDaNovaPartida();
        selecao.proximoModo();
        assertEquals(Dificuldade.MEDIO, selecao.getDificuldade());
        selecao.dificuldadeAnterior();
        assertEquals(ModoDeJogo.PERSEGUICAO, selecao.getModo());
        assertEquals(Dificuldade.FACIL, selecao.getDificuldade());
    }
}
