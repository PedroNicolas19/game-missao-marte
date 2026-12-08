package br.unifor.missaomarte.gdx;

import java.util.Random;

/**
 * Tremor da tela depois de uma colisão: começa forte e diminui até zero.
 * O desenho do mundo é deslocado por (deslocamentoX, deslocamentoY) a cada quadro.
 */
final class Tremor {

    private final Random random;
    private final Temporizador tempo = new Temporizador();
    private float intensidade;

    Tremor(Random random) {
        this.random = random;
    }

    /** @param intensidade deslocamento máximo, em pixels do mundo */
    void iniciar(float intensidade, float duracao) {
        this.intensidade = intensidade;
        tempo.iniciar(duracao);
    }

    void atualizar(float delta) {
        tempo.atualizar(delta);
    }

    /** Deslocamento máximo neste momento: decai em linha reta de intensidade até 0. */
    float amplitude() {
        return intensidade * tempo.fracaoRestante();
    }

    float deslocamentoX() {
        return (random.nextFloat() * 2f - 1f) * amplitude();
    }

    float deslocamentoY() {
        return (random.nextFloat() * 2f - 1f) * amplitude();
    }

    boolean isAtivo() {
        return tempo.isAtivo();
    }
}
