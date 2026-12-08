package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;

/**
 * Tecla M liga e desliga o som em qualquer tela. É instalado num só lugar (a
 * TelaBase põe este processador na frente da tela, num InputMultiplexer), e não
 * repetido em cada tela. A tela de nova partida fica de fora, porque lá o M é
 * uma letra do nome do piloto.
 */
final class AtalhoDoSom extends InputAdapter {

    private final TocadorDeSom tocador;

    AtalhoDoSom(TocadorDeSom tocador) {
        this.tocador = tocador;
    }

    @Override
    public boolean keyDown(int tecla) {
        if (tecla == Keys.M) {
            tocador.alternarMudo();
            return true;
        }
        return false;
    }
}
