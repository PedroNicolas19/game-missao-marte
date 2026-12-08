package br.unifor.missaomarte.gdx;

/**
 * Contagem regressiva simples, usada pelo flash vermelho e pela nave piscando
 * depois de uma colisão.
 */
final class Temporizador {

    private float duracao;
    private float restante;

    void iniciar(float segundos) {
        duracao = segundos;
        restante = segundos;
    }

    void atualizar(float delta) {
        restante = Math.max(0f, restante - delta);
    }

    boolean isAtivo() {
        return restante > 0f;
    }

    /** 1 no início, 0 no fim. */
    float fracaoRestante() {
        return duracao <= 0f ? 0f : restante / duracao;
    }

    float getRestante() {
        return restante;
    }
}
