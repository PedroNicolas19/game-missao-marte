package br.unifor.missaomarte.gdx.toque;

import java.util.List;

/**
 * Uma região tocável de um menu ou formulário, ligada a uma tecla: tocar nela
 * faz exatamente o que a tecla faz (a tela recebe o mesmo keyDown). Com rótulo,
 * a região é desenhada como botão; sem rótulo, é uma linha de opção que já
 * aparece escrita na tela.
 *
 * Sem libGDX: a tecla é só o código int de Input.Keys.
 */
public record AreaDeToque(Retangulo retangulo, int tecla, String rotulo) {

    public static AreaDeToque botao(float x, float y, float largura, float altura, int tecla, String rotulo) {
        return new AreaDeToque(new Retangulo(x, y, largura, altura), tecla, rotulo);
    }

    public static AreaDeToque linha(float x, float y, float largura, float altura, int tecla) {
        return new AreaDeToque(new Retangulo(x, y, largura, altura), tecla, null);
    }

    public boolean isBotao() {
        return rotulo != null;
    }

    /** @return a primeira área que contém o ponto, ou null */
    public static AreaDeToque em(List<AreaDeToque> areas, float x, float y) {
        for (AreaDeToque area : areas) {
            if (area.retangulo().contem(x, y)) {
                return area;
            }
        }
        return null;
    }
}
