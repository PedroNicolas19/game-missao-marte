package br.unifor.missaomarte.gdx;

/**
 * Efeito de uma execução (explosão, brilho, faíscas) numa casa do mapa. Guarda o
 * próprio tempo, distribui os quadros igualmente pela duração e termina sozinho.
 */
final class EfeitoAnimado {

    private final Imagem imagem;
    private final float x;
    private final float y;
    private final float duracao;
    private float tempo;

    /** @param x casa (com fração) onde o efeito fica centrado; y idem */
    EfeitoAnimado(Imagem imagem, float x, float y) {
        this.imagem = imagem;
        this.x = x;
        this.y = y;
        this.duracao = imagem.getDuracao();
    }

    void atualizar(float delta) {
        tempo += delta;
    }

    /** Quadro a desenhar agora, de 0 a quadros - 1. */
    int quadroAtual() {
        int quadro = (int) (tempo / duracao * imagem.getQuadros());
        return Math.min(quadro, imagem.getQuadros() - 1);
    }

    boolean terminou() {
        return tempo >= duracao;
    }

    Imagem getImagem() { return imagem; }
    float getX() { return x; }
    float getY() { return y; }
}
