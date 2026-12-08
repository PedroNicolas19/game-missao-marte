package br.unifor.missaomarte.aplicacao.servidor;

import br.unifor.missaomarte.dominio.Dificuldade;

/** Uma linha do Top 10 global: a melhor vitória de um jogador. */
public record LinhaRankingGlobal(int posicao, String nome, int pontuacao, Dificuldade dificuldade,
                                 long duracaoSegundos, int movimentos) {
}
