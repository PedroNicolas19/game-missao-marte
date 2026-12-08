package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.Professor;
import br.unifor.missaomarte.dominio.StatusMissao;
import br.unifor.missaomarte.dominio.TipoEvento;
import org.junit.jupiter.api.Test;

import java.time.Clock;

import static br.unifor.missaomarte.DadosDeTeste.contem;
import static br.unifor.missaomarte.DadosDeTeste.missaoVazia;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcaoTest {

    private final Missao missao = missaoVazia(5, 20);
    private final Partida partida = new Partida("Ana", Dificuldade.MEDIO, missao,
            new ServicoRanking(new RepositorioRankingEmMemoria()), Clock.systemUTC());

    @Test
    void cimaDiminuiYComoNoConsole() {
        Acao.CIMA.executarEm(partida);

        assertEquals(new Posicao(0, -1), missao.getNave().getPosicao());
        assertEquals(1, missao.getMovimentos());
        assertEquals(19, missao.getPontos());
    }

    @Test
    void cadaDirecaoMoveParaOLadoCerto() {
        Acao.DIREITA.executarEm(partida);
        Acao.BAIXO.executarEm(partida);
        Acao.BAIXO.executarEm(partida);
        Acao.ESQUERDA.executarEm(partida);

        assertEquals(new Posicao(0, 2), missao.getNave().getPosicao());
        assertEquals(4, missao.getMovimentos());
    }

    @Test
    void embarcarUsaARegraDaMissao() {
        // Um passageiro longe mantém a missão em andamento (sem ninguém na superfície,
        // a nave na plataforma já cumpriria a missão no primeiro turno).
        missao.adicionarPassageiro(new Professor("Dr. Lima", new Posicao(3, 3)));
        assertTrue(contem(Acao.EMBARCAR.executarEm(partida), TipoEvento.NENHUM_PASSAGEIRO));

        missao.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(0, 0)));
        assertTrue(contem(Acao.EMBARCAR.executarEm(partida), TipoEvento.PASSAGEIRO_EMBARCADO));
        assertEquals(1, missao.getNave().getQuantidadeABordo());
    }

    @Test
    void invalidaNaoMudaNadaENaoConsomeTurno() {
        assertTrue(Acao.INVALIDA.executarEm(partida).isEmpty());

        assertFalse(Acao.INVALIDA.consomeTurno());
        assertEquals(Posicao.ORIGEM, missao.getNave().getPosicao());
        assertEquals(0, missao.getMovimentos());
        assertEquals(20, missao.getPontos());
    }

    @Test
    void sairAbortaAMissaoSemSerTurno() {
        Acao.SAIR.executarEm(partida);

        assertEquals(StatusMissao.ABORTADA, missao.getStatus());
        assertFalse(Acao.SAIR.consomeTurno());
        assertTrue(Acao.CIMA.consomeTurno());
        assertTrue(Acao.EMBARCAR.consomeTurno());
    }
}
