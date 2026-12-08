package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Dificuldade;

/**
 * O que o jogador escolheu na tela de nova missão: dificuldade e modo dos
 * inimigos. As duas escolhas giram (depois da última vem a primeira).
 *
 * Fica fora da tela para poder ser testada sem libGDX. Começa no Médio e no
 * modo clássico, como as fases anteriores.
 */
public class SelecaoDaNovaPartida {

    private static final Dificuldade[] DIFICULDADES = Dificuldade.values();
    private static final ModoDeJogo[] MODOS = ModoDeJogo.values();

    private int indiceDificuldade = Dificuldade.MEDIO.ordinal();
    private int indiceModo = ModoDeJogo.CLASSICO.ordinal();

    public void dificuldadeAnterior() { indiceDificuldade = anterior(indiceDificuldade, DIFICULDADES.length); }
    public void proximaDificuldade() { indiceDificuldade = proximo(indiceDificuldade, DIFICULDADES.length); }
    public void modoAnterior() { indiceModo = anterior(indiceModo, MODOS.length); }
    public void proximoModo() { indiceModo = proximo(indiceModo, MODOS.length); }

    public Dificuldade getDificuldade() { return DIFICULDADES[indiceDificuldade]; }
    public ModoDeJogo getModo() { return MODOS[indiceModo]; }

    private static int anterior(int indice, int total) {
        return (indice + total - 1) % total;
    }

    private static int proximo(int indice, int total) {
        return (indice + 1) % total;
    }
}
