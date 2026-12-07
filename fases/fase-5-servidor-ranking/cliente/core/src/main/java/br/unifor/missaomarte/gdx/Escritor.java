package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;

/** Ajuda a escrever com a fonte padrão: alinhado, centralizado ou quebrando linhas. */
final class Escritor {

    private final GlyphLayout medidor = new GlyphLayout();

    /** Escreve com o topo do texto em y (o draw do BitmapFont usa o y como topo). */
    void escrever(SpriteBatch batch, BitmapFont fonte, String texto, float x, float y, Color cor) {
        fonte.setColor(cor);
        fonte.draw(batch, texto, x, y);
    }

    /** @return altura ocupada pelo texto */
    float escreverComQuebra(SpriteBatch batch, BitmapFont fonte, String texto, float x, float y,
                            float largura, Color cor) {
        medidor.setText(fonte, texto, cor, largura, Align.left, true);
        fonte.draw(batch, medidor, x, y);
        return medidor.height;
    }

    void escreverCentralizado(SpriteBatch batch, BitmapFont fonte, String texto, float centroX, float centroY,
                              Color cor) {
        fonte.setColor(cor);
        medidor.setText(fonte, texto);
        fonte.draw(batch, medidor, centroX - medidor.width / 2f, centroY + medidor.height / 2f);
    }

    /** Escreve alinhado à direita, terminando em xDireito. */
    void escreverADireita(SpriteBatch batch, BitmapFont fonte, String texto, float xDireito, float y, Color cor) {
        fonte.setColor(cor);
        medidor.setText(fonte, texto);
        fonte.draw(batch, medidor, xDireito - medidor.width, y);
    }

    float largura(BitmapFont fonte, String texto) {
        medidor.setText(fonte, texto);
        return medidor.width;
    }
}
