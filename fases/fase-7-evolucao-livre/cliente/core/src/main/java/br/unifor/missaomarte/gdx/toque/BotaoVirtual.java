package br.unifor.missaomarte.gdx.toque;

import br.unifor.missaomarte.aplicacao.Acao;

/**
 * Botões desenhados na tela da partida no modo toque. Cada um vira a MESMA
 * {@link Acao} da tecla correspondente (W/setas, E, Q/Esc): a Partida recebe a
 * ação e não sabe se ela veio do teclado, do dedo ou de um controle.
 *
 * O Som não é uma ação da partida (não gasta turno): faz o mesmo que a tecla M.
 */
public enum BotaoVirtual {

    CIMA("Cima", Acao.CIMA),
    BAIXO("Baixo", Acao.BAIXO),
    ESQUERDA("Esq.", Acao.ESQUERDA),
    DIREITA("Dir.", Acao.DIREITA),
    EMBARCAR("Embarcar", Acao.EMBARCAR),
    SOM("Som", null),
    ABORTAR("Abortar", Acao.SAIR);

    private final String rotulo;
    private final Acao acao;

    BotaoVirtual(String rotulo, Acao acao) {
        this.rotulo = rotulo;
        this.acao = acao;
    }

    public String rotulo() {
        return rotulo;
    }

    /** @return a ação da partida, ou null no botão Som */
    public Acao acao() {
        return acao;
    }

    /** Só as setas repetem enquanto o dedo está apoiado, como as teclas de movimento. */
    public boolean repete() {
        return this == CIMA || this == BAIXO || this == ESQUERDA || this == DIREITA;
    }
}
