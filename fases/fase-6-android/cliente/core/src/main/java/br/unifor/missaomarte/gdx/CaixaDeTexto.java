package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

import java.util.function.Consumer;

/**
 * Caixa de texto nativa do sistema (no Android, um diálogo com o teclado da
 * tela). Usada quando a plataforma não tem teclado físico.
 *
 * A resposta chega em OUTRA thread (a da interface do Android), e não na de
 * desenho. Por isso ela é repassada com Gdx.app.postRunnable antes de mexer no
 * formulário, como as respostas da rede no ServidorHttp.
 */
final class CaixaDeTexto {

    private CaixaDeTexto() {
    }

    /**
     * @param senha      true: teclado de senha e caixa VAZIA (o valor atual nunca é preenchido)
     * @param aoConfirmar recebe o texto na thread de desenho; não é chamado se o jogador cancelar
     */
    static void pedir(String titulo, String textoAtual, String dica, boolean senha, Input.OnscreenKeyboardType tipo,
                      Consumer<String> aoConfirmar) {
        Gdx.input.getTextInput(new Input.TextInputListener() {
            @Override
            public void input(String texto) {
                Gdx.app.postRunnable(() -> aoConfirmar.accept(texto));
            }

            @Override
            public void canceled() {
                // nada muda
            }
        }, titulo, senha ? "" : textoAtual, dica, senha ? Input.OnscreenKeyboardType.Password : tipo);
    }
}
