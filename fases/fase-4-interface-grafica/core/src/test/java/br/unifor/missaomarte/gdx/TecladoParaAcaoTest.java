package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.Acao;
import com.badlogic.gdx.Input.Keys;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Input.Keys só tem constantes int: o teste não abre janela nem usa OpenGL. */
class TecladoParaAcaoTest {

    @Test
    void letrasWasdMovem() {
        assertEquals(Acao.CIMA, TecladoParaAcao.converter(Keys.W));
        assertEquals(Acao.BAIXO, TecladoParaAcao.converter(Keys.S));
        assertEquals(Acao.ESQUERDA, TecladoParaAcao.converter(Keys.A));
        assertEquals(Acao.DIREITA, TecladoParaAcao.converter(Keys.D));
    }

    @Test
    void setasMovem() {
        assertEquals(Acao.CIMA, TecladoParaAcao.converter(Keys.UP));
        assertEquals(Acao.BAIXO, TecladoParaAcao.converter(Keys.DOWN));
        assertEquals(Acao.ESQUERDA, TecladoParaAcao.converter(Keys.LEFT));
        assertEquals(Acao.DIREITA, TecladoParaAcao.converter(Keys.RIGHT));
    }

    @Test
    void eOuCEmbarcam() {
        assertEquals(Acao.EMBARCAR, TecladoParaAcao.converter(Keys.E));
        assertEquals(Acao.EMBARCAR, TecladoParaAcao.converter(Keys.C));
    }

    @Test
    void qOuEscSaem() {
        assertEquals(Acao.SAIR, TecladoParaAcao.converter(Keys.Q));
        assertEquals(Acao.SAIR, TecladoParaAcao.converter(Keys.ESCAPE));
    }

    @Test
    void teclaDesconhecidaEInvalida() {
        assertEquals(Acao.INVALIDA, TecladoParaAcao.converter(Keys.Z));
        assertEquals(Acao.INVALIDA, TecladoParaAcao.converter(Keys.SPACE));
        assertEquals(Acao.INVALIDA, TecladoParaAcao.converter(Keys.NUM_1));
    }
}
