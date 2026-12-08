package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Inimigo;
import br.unifor.missaomarte.dominio.MovimentoPerseguidor;
import br.unifor.missaomarte.dominio.Posicao;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImagemDoPerseguidorTest {

    @Test
    void perseguidorTemImagemPropria() {
        assertEquals(Imagem.PERSEGUIDOR, ImagemDoSimbolo.de('C'));
        assertEquals(Imagem.PERSEGUIDOR,
                ImagemDoSimbolo.de(new Inimigo(Posicao.ORIGEM, new MovimentoPerseguidor()).getSimbolo()));
    }

    @Test
    void inimigoComumContinuaComAImagemDeSempre() {
        assertEquals(Imagem.INIMIGO, ImagemDoSimbolo.de(new Inimigo(Posicao.ORIGEM).getSimbolo()));
    }
}
