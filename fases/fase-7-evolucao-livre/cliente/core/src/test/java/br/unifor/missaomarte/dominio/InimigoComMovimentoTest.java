package br.unifor.missaomarte.dominio;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** O Inimigo delega o passo ao movimento recebido (Strategy). */
class InimigoComMovimentoTest {

    private final Mapa mapa = new Mapa(5);

    @Test
    void semMovimentoInformadoEOAleatorioDeSempre() {
        Inimigo inimigo = new Inimigo(new Posicao(1, 1));
        assertInstanceOf(MovimentoAleatorio.class, inimigo.getMovimento());
        assertEquals('X', inimigo.getSimbolo());
    }

    @Test
    void movimentoNuloERecusado() {
        assertThrows(IllegalArgumentException.class, () -> new Inimigo(Posicao.ORIGEM, null));
    }

    @Test
    void simboloVemDoMovimento() {
        assertEquals('C', new Inimigo(Posicao.ORIGEM, new MovimentoPerseguidor()).getSimbolo());
    }

    @Test
    void perseguidorAndaEmDirecaoANave() {
        Inimigo inimigo = new Inimigo(new Posicao(3, 0), new MovimentoPerseguidor());
        inimigo.mover(new Random(1), mapa, Posicao.ORIGEM);
        assertEquals(new Posicao(2, 0), inimigo.getPosicao());
    }

    @Test
    void moverSemNaveDeixaOPerseguidorParado() {
        Inimigo inimigo = new Inimigo(new Posicao(3, 0), new MovimentoPerseguidor());
        inimigo.mover(new Random(1), mapa);
        assertEquals(new Posicao(3, 0), inimigo.getPosicao());
    }
}
