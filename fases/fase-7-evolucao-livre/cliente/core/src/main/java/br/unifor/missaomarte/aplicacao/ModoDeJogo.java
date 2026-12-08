package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.MovimentoAleatorio;
import br.unifor.missaomarte.dominio.MovimentoDoInimigo;
import br.unifor.missaomarte.dominio.MovimentoPerseguidor;

/**
 * Como os inimigos se comportam na partida (Fase 7). O jogador escolhe na
 * Nova missão.
 *
 * Cada modo fabrica o movimento dos inimigos (Factory Method). Um movimento novo
 * é criado para cada inimigo, porque o perseguidor guarda estado.
 */
public enum ModoDeJogo {

    /** Inimigos andam em direção sorteada, como nas Fases 0 a 6. */
    CLASSICO("Clássicos") {
        @Override
        public MovimentoDoInimigo novoMovimento() {
            return new MovimentoAleatorio();
        }
    },

    /** Inimigos perseguem a nave, em turnos alternados. */
    PERSEGUICAO("Perseguidores") {
        @Override
        public MovimentoDoInimigo novoMovimento() {
            return new MovimentoPerseguidor();
        }
    };

    private final String rotulo;

    ModoDeJogo(String rotulo) {
        this.rotulo = rotulo;
    }

    /** O movimento de um inimigo novo neste modo. */
    public abstract MovimentoDoInimigo novoMovimento();

    /** Texto para o jogador: "Inimigos: Clássicos" ou "Inimigos: Perseguidores". */
    @Override
    public String toString() {
        return rotulo;
    }
}
