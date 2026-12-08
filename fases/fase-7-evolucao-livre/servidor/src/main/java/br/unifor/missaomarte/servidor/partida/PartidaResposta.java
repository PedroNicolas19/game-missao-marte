package br.unifor.missaomarte.servidor.partida;

import java.time.Instant;

/** Uma partida como a API devolve: sem dados do usuário. */
public record PartidaResposta(Long id, Dificuldade dificuldade, Resultado resultado, int pontuacao,
                              int duracaoSegundos, int movimentos, Instant dataHora) {

    static PartidaResposta de(Partida partida) {
        return new PartidaResposta(partida.getId(), partida.getDificuldade(), partida.getResultado(),
                partida.getPontuacao(), partida.getDuracaoSegundos(), partida.getMovimentos(),
                partida.getDataHora());
    }
}
