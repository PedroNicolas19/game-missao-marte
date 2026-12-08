package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.Acao;
import com.badlogic.gdx.Input.Keys;

/**
 * Converte o código de uma tecla do libGDX em uma {@link Acao} do jogo.
 *
 * Fica fora da tela da partida para poder ser testado sem janela (Input.Keys são
 * só constantes int) e para que outro esquema de controle, como os botões de toque
 * da Fase 6, produza as mesmas ações sem mexer na tela nem na Partida.
 *
 * Controle (gamepad) no Android: o sistema entrega os botões como teclas. O
 * direcional usa os MESMOS códigos das setas (Keys.DPAD_UP == Keys.UP), por isso
 * já funciona pelos cases das setas; um case DPAD_UP ao lado do UP nem compilaria
 * (rótulo repetido). O botão A embarca e o B aborta.
 */
final class TecladoParaAcao {

    private TecladoParaAcao() {
    }

    static Acao converter(int tecla) {
        switch (tecla) {
            case Keys.W:
            case Keys.UP:
                return Acao.CIMA;
            case Keys.S:
            case Keys.DOWN:
                return Acao.BAIXO;
            case Keys.A:
            case Keys.LEFT:
                return Acao.ESQUERDA;
            case Keys.D:
            case Keys.RIGHT:
                return Acao.DIREITA;
            case Keys.E:
            case Keys.C: // tecla de embarque da versão console
            case Keys.BUTTON_A:
                return Acao.EMBARCAR;
            case Keys.Q:
            case Keys.ESCAPE:
            case Keys.BUTTON_B:
                return Acao.SAIR;
            default:
                return Acao.INVALIDA;
        }
    }
}
