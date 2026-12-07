package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Asteroide;
import br.unifor.missaomarte.dominio.Astronauta;
import br.unifor.missaomarte.dominio.Engenheiro;
import br.unifor.missaomarte.dominio.Inimigo;
import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Nave;
import br.unifor.missaomarte.dominio.PlataformaDePouso;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.Professor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A imagem vem do símbolo que cada objeto do domínio informa. */
class ImagemDoSimboloTest {

    private static final Posicao P = new Posicao(1, 1);

    @Test
    void cadaObjetoDoDominioTemSuaImagem() {
        assertEquals(Imagem.NAVE, ImagemDoSimbolo.de(new Nave("A-1", 5).getSimbolo()));
        assertEquals(Imagem.BASE, ImagemDoSimbolo.de(PlataformaDePouso.de(new Mapa(5)).getSimbolo()));
        assertEquals(Imagem.ASTEROIDE, ImagemDoSimbolo.de(new Asteroide(P).getSimbolo()));
        assertEquals(Imagem.INIMIGO, ImagemDoSimbolo.de(new Inimigo(P).getSimbolo()));
        assertEquals(Imagem.PASSAGEIRO_PROFESSOR, ImagemDoSimbolo.de(new Professor("Dr. Silva", P).getSimbolo()));
        assertEquals(Imagem.PASSAGEIRO_ENGENHEIRO, ImagemDoSimbolo.de(new Engenheiro("Eng. Rosa", P).getSimbolo()));
        assertEquals(Imagem.PASSAGEIRO_ASTRONAUTA, ImagemDoSimbolo.de(new Astronauta("Ast. Maria", P).getSimbolo()));
    }

    @Test
    void simboloDesconhecidoUsaImagemGenerica() {
        assertEquals(Imagem.DESCONHECIDO, ImagemDoSimbolo.de('Z'));
        assertEquals(Imagem.DESCONHECIDO, ImagemDoSimbolo.de('?'));
    }
}
