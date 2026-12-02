package br.unifor.missaomarte.dominio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Os símbolos que a tela gráfica desenha são os mesmos da legenda do console. */
class ObjetoRenderizavelTest {

    private final Posicao p = new Posicao(2, -1);

    @Test
    void cadaObjetoInformaOProprioSimbolo() {
        assertEquals('@', new Nave("A-1", 5).getSimbolo());
        assertEquals('P', new Professor("Dr. Silva", p).getSimbolo());
        assertEquals('E', new Engenheiro("Eng. Rosa", p).getSimbolo());
        assertEquals('T', new Astronauta("Ast. Maria", p).getSimbolo());
        assertEquals('#', new Asteroide(p).getSimbolo());
        assertEquals('X', new Inimigo(p).getSimbolo());
        assertEquals('L', PlataformaDePouso.de(new Mapa(5)).getSimbolo());
    }

    @Test
    void plataformaFicaNaOrigemDoMapa() {
        assertEquals(Posicao.ORIGEM, PlataformaDePouso.de(new Mapa(5)).getPosicao());
    }
}
