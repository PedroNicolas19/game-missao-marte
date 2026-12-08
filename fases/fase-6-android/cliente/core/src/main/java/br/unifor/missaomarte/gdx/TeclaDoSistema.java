package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Input.Keys;

/**
 * Teclas do sistema que viram uma tecla do jogo antes de chegar à tela. Hoje só
 * a tecla Voltar do Android: ela vale o mesmo que o Esc em todas as telas
 * (volta à tela anterior, aborta a partida e, no menu, sai do jogo).
 *
 * A tecla Voltar só chega ao jogo porque o MissaoMarteJogo a captura com
 * Gdx.input.setCatchKey(Keys.BACK, true); sem isso o Android fecharia o
 * aplicativo. Sem libGDX além das constantes de Input.Keys: testável sem janela.
 */
final class TeclaDoSistema {

    private TeclaDoSistema() {
    }

    /** @return a tecla equivalente do jogo, ou a própria tecla se não houver tradução */
    static int traduzir(int tecla) {
        return tecla == Keys.BACK ? Keys.ESCAPE : tecla;
    }
}
