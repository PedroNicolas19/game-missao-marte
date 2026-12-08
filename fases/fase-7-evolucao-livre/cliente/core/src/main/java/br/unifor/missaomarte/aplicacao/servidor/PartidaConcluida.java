package br.unifor.missaomarte.aplicacao.servidor;

import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.StatusMissao;

/** O que o cliente envia ao servidor quando uma partida termina em vitória ou derrota. */
public record PartidaConcluida(Dificuldade dificuldade, ResultadoPartida resultado, int pontuacao,
                               long duracaoSegundos, int movimentos) {

    /**
     * Monta a partida concluída a partir da partida jogada.
     *
     * @throws IllegalStateException se a partida ainda está em andamento ou foi abortada
     */
    public static PartidaConcluida de(Partida partida) {
        Missao missao = partida.getMissao();
        StatusMissao status = missao.getStatus();
        ResultadoPartida resultado;
        if (status == StatusMissao.CUMPRIDA) {
            resultado = ResultadoPartida.VITORIA;
        } else if (status == StatusMissao.FRACASSADA) {
            resultado = ResultadoPartida.DERROTA;
        } else {
            throw new IllegalStateException("Só uma partida vencida ou perdida pode ser enviada (status " + status + ").");
        }
        return new PartidaConcluida(partida.getDificuldade(), resultado, missao.getPontos(),
                partida.getDuracaoSegundos(), missao.getMovimentos());
    }
}
