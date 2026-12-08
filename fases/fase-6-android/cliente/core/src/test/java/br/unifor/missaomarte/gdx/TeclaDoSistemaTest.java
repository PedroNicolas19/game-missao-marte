package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Input.Keys;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tecla Voltar do Android: vale o mesmo que o Esc em todas as telas. */
class TeclaDoSistemaTest {

    @Test
    void voltarViraEsc() {
        assertEquals(Keys.ESCAPE, TeclaDoSistema.traduzir(Keys.BACK));
    }

    @Test
    void demaisTeclasPassamSemMudanca() {
        for (int tecla : new int[] {Keys.ESCAPE, Keys.ENTER, Keys.UP, Keys.M, Keys.BUTTON_A}) {
            assertEquals(tecla, TeclaDoSistema.traduzir(tecla));
        }
    }
}
