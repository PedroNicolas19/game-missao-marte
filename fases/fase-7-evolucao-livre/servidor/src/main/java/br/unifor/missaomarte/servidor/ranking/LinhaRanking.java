package br.unifor.missaomarte.servidor.ranking;

import br.unifor.missaomarte.servidor.partida.Dificuldade;

import java.time.Instant;

/** Uma linha do ranking global: só o nome público do jogador, nada de id, senha ou hash. */
public record LinhaRanking(int posicao, String nome, int pontuacao, Dificuldade dificuldade,
                           int duracaoSegundos, int movimentos, Instant dataHora) {
}
