package br.unifor.missaomarte.gdx;

/**
 * O que muda entre as plataformas e o jogo precisa saber. O lançador de cada
 * plataforma escolhe os valores; o core não pergunta "estou no Android?".
 *
 * @param toque              mostra os botões virtuais, aceita toque nos menus e usa
 *                           o ExtendViewport (Android, ou desktop com -Dmissaomarte.toque=true)
 * @param caixaDeTextoNativa campos de texto abrem a caixa de texto do sistema
 *                           (Android: não há teclado físico). No desktop o teclado digita.
 */
public record Plataforma(boolean toque, boolean caixaDeTextoNativa) {

    /** Android: toque e caixa de texto nativa. */
    public static final Plataforma ANDROID = new Plataforma(true, true);

    /** Desktop: teclado sempre; toque (o mouse faz o papel do dedo) só se pedido. */
    public static Plataforma desktop(boolean modoToque) {
        return new Plataforma(modoToque, false);
    }
}
