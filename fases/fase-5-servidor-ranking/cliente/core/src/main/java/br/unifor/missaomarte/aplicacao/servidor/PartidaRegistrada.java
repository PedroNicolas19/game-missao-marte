package br.unifor.missaomarte.aplicacao.servidor;

import br.unifor.missaomarte.dominio.Dificuldade;

import java.time.Instant;

/** Uma partida como o servidor a guardou (resposta do envio e linhas do histórico). */
public record PartidaRegistrada(Dificuldade dificuldade, ResultadoPartida resultado, int pontuacao,
                                long duracaoSegundos, int movimentos, Instant dataHora) {
}
