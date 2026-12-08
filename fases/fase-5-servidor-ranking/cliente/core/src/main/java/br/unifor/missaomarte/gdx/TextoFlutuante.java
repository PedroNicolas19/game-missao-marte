package br.unifor.missaomarte.gdx;

/**
 * Texto que sobe, fica transparente e some (por exemplo "+30" ou "-1 vida").
 *
 * As coordenadas são casas do mapa. No jogo o y cresce para baixo, então subir
 * na tela é diminuir o y da casa; a conversão para pixels fica na MapaGeometria.
 */
final class TextoFlutuante {

    static final float DURACAO = 1.1f;
    /** Quantas casas o texto sobe até sumir. */
    static final float SUBIDA = 0.9f;

    enum Tom { POSITIVO, NEGATIVO, NEUTRO }

    private final String texto;
    private final Tom tom;
    private final float x;
    private final float yInicial;
    private float tempo;

    TextoFlutuante(String texto, Tom tom, float x, float y) {
        this.texto = texto;
        this.tom = tom;
        this.x = x;
        this.yInicial = y;
    }

    void atualizar(float delta) {
        tempo += delta;
    }

    private float progresso() {
        return Math.min(1f, tempo / DURACAO);
    }

    float getY() {
        return yInicial - SUBIDA * progresso();
    }

    /** 1 = opaco no início, 0 = invisível no fim. */
    float alfa() {
        return 1f - progresso();
    }

    boolean terminou() {
        return tempo >= DURACAO;
    }

    String getTexto() { return texto; }
    Tom getTom() { return tom; }
    float getX() { return x; }
}
