package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.MovimentoAleatorio;
import br.unifor.missaomarte.dominio.MovimentoPerseguidor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class ModoDeJogoTest {

    @Test
    void rotulosParaOJogador() {
        assertEquals("Clássicos", ModoDeJogo.CLASSICO.toString());
        assertEquals("Perseguidores", ModoDeJogo.PERSEGUICAO.toString());
    }

    @Test
    void cadaModoFabricaOSeuMovimento() {
        assertInstanceOf(MovimentoAleatorio.class, ModoDeJogo.CLASSICO.novoMovimento());
        assertInstanceOf(MovimentoPerseguidor.class, ModoDeJogo.PERSEGUICAO.novoMovimento());
    }

    @Test
    void movimentoNovoACadaChamada() {
        assertNotSame(ModoDeJogo.PERSEGUICAO.novoMovimento(), ModoDeJogo.PERSEGUICAO.novoMovimento());
    }
}
