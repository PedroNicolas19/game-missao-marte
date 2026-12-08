package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Asteroide;
import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.Professor;
import br.unifor.missaomarte.dominio.StatusMissao;
import br.unifor.missaomarte.dominio.TipoEvento;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static br.unifor.missaomarte.DadosDeTeste.contem;
import static br.unifor.missaomarte.DadosDeTeste.missaoVazia;
import static br.unifor.missaomarte.aplicacao.OcorrenciaTurno.COLISAO;
import static br.unifor.missaomarte.aplicacao.OcorrenciaTurno.DERROTA;
import static br.unifor.missaomarte.aplicacao.OcorrenciaTurno.EMBARQUE;
import static br.unifor.missaomarte.aplicacao.OcorrenciaTurno.ENTREGA;
import static br.unifor.missaomarte.aplicacao.OcorrenciaTurno.MOVIMENTO;
import static br.unifor.missaomarte.aplicacao.OcorrenciaTurno.VITORIA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ocorrências que a Partida informa a cada turno (para a tela tocar sons e
 * mostrar efeitos) e a duração que para de correr no fim.
 *
 * As missões têm um passageiro longe da nave quando o teste não é de vitória:
 * sem passageiros, o primeiro turno já termina a missão.
 */
class PartidaOcorrenciasTest {

    private final RelogioDeTeste relogio = new RelogioDeTeste();

    private Partida partida(Missao missao) {
        return new Partida("Ana", Dificuldade.MEDIO, missao,
                new ServicoRanking(new RepositorioRankingEmMemoria()), relogio);
    }

    private static Missao comPassageiroLonge(int pontos) {
        Missao missao = missaoVazia(3, pontos);
        missao.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(3, 3)));
        return missao;
    }

    @Test
    void moverGeraMovimento() {
        Partida partida = partida(comPassageiroLonge(20));

        assertEquals(List.of(MOVIMENTO), partida.executar(Acao.DIREITA).ocorrencias());
    }

    @Test
    void moverContraABordaGastaTurnoMasNaoGeraMovimento() {
        Missao missao = comPassageiroLonge(20);
        Partida partida = partida(missao);
        partida.executar(Acao.CIMA);
        partida.executar(Acao.CIMA);
        partida.executar(Acao.CIMA); // y = -3, borda do mapa de tamanho 3

        ResultadoTurno resultado = partida.executar(Acao.CIMA);

        assertEquals(List.of(), resultado.ocorrencias(), "a nave ficou parada");
        assertEquals(4, missao.getMovimentos(), "a regra conta o movimento mesmo parado na borda");
    }

    @Test
    void embarqueGeraEmbarque() {
        Missao missao = comPassageiroLonge(20);
        missao.adicionarPassageiro(new Professor("Dr. Lima", new Posicao(1, 0)));
        Partida partida = partida(missao);
        partida.executar(Acao.DIREITA);

        assertEquals(List.of(EMBARQUE), partida.executar(Acao.EMBARCAR).ocorrencias());
    }

    @Test
    void embarcarSemPassageiroNaoGeraOcorrencia() {
        Partida partida = partida(comPassageiroLonge(20));

        ResultadoTurno resultado = partida.executar(Acao.EMBARCAR);

        assertEquals(List.of(), resultado.ocorrencias());
        assertTrue(contem(resultado.eventos(), TipoEvento.NENHUM_PASSAGEIRO), "a mensagem continua vindo do domínio");
    }

    @Test
    void colisaoGeraColisao() {
        Missao missao = comPassageiroLonge(20);
        missao.adicionarAsteroide(new Asteroide(new Posicao(0, 1)));
        Partida partida = partida(missao);

        assertEquals(List.of(MOVIMENTO, COLISAO), partida.executar(Acao.BAIXO).ocorrencias());
    }

    @Test
    void naveDestruidaGeraColisaoEDerrota() {
        Missao missao = comPassageiroLonge(20);
        missao.adicionarAsteroide(new Asteroide(new Posicao(0, 1)));
        Partida partida = partida(missao);
        partida.executar(Acao.BAIXO);    // 2 vidas
        partida.executar(Acao.EMBARCAR); // continua no asteroide: 1 vida

        ResultadoTurno resultado = partida.executar(Acao.EMBARCAR);

        assertEquals(List.of(COLISAO, DERROTA), resultado.ocorrencias());
        assertEquals(StatusMissao.FRACASSADA, missao.getStatus());
    }

    @Test
    void pontuacaoZeradaGeraDerrota() {
        Partida partida = partida(comPassageiroLonge(1));

        assertEquals(List.of(MOVIMENTO, DERROTA), partida.executar(Acao.DIREITA).ocorrencias());
    }

    @Test
    void acoplarComTodosABordoGeraEntregaEVitoria() {
        Missao missao = missaoVazia(3, 20);
        missao.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(1, 0)));
        Partida partida = partida(missao);
        partida.executar(Acao.DIREITA);
        partida.executar(Acao.EMBARCAR);

        ResultadoTurno resultado = partida.executar(Acao.ESQUERDA);

        assertEquals(List.of(MOVIMENTO, ENTREGA, VITORIA), resultado.ocorrencias());
        assertTrue(resultado.contem(VITORIA));
    }

    @Test
    void comandoInvalidoNaoGeraNada() {
        Missao missao = comPassageiroLonge(20);
        Partida partida = partida(missao);

        ResultadoTurno resultado = partida.executar(Acao.INVALIDA);

        assertEquals(List.of(), resultado.ocorrencias());
        assertEquals(List.of(), resultado.eventos());
        assertEquals(0, missao.getMovimentos());
    }

    @Test
    void sairNaoGeraOcorrencias() {
        Missao missao = comPassageiroLonge(20);
        Partida partida = partida(missao);

        ResultadoTurno resultado = partida.executar(Acao.SAIR);

        assertEquals(List.of(), resultado.ocorrencias());
        assertEquals(StatusMissao.ABORTADA, missao.getStatus());
    }

    @Test
    void duracaoCorreDuranteAPartida() {
        Partida partida = partida(comPassageiroLonge(20));
        relogio.avancar(Duration.ofSeconds(7));

        assertEquals(7, partida.getDuracaoSegundos());
    }

    @Test
    void duracaoParaQuandoAPartidaTermina() {
        Missao missao = missaoVazia(3, 20);
        missao.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(1, 0)));
        Partida partida = partida(missao);
        partida.executar(Acao.DIREITA);
        partida.executar(Acao.EMBARCAR);
        relogio.avancar(Duration.ofSeconds(12));
        partida.executar(Acao.ESQUERDA); // vitória aos 12 s

        relogio.avancar(Duration.ofSeconds(30)); // jogador fica olhando a caixa de vitória
        ResumoPartida resumo = partida.concluir();

        assertEquals(12, partida.getDuracaoSegundos(), "HUD mostra o tempo do fim");
        assertEquals(12, resumo.tempoSegundos(), "resumo e ranking gravam o mesmo tempo");
    }

    @Test
    void duracaoParaAoAbortar() {
        Partida partida = partida(comPassageiroLonge(20));
        relogio.avancar(Duration.ofSeconds(5));
        partida.executar(Acao.SAIR);
        relogio.avancar(Duration.ofSeconds(60));

        assertEquals(5, partida.getDuracaoSegundos());
    }

    /** Relógio que só anda quando o teste manda. */
    private static final class RelogioDeTeste extends Clock {

        private Instant agora = Instant.parse("2026-11-28T10:00:00Z");

        void avancar(Duration duracao) {
            agora = agora.plus(duracao);
        }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return this; }
        @Override public Instant instant() { return agora; }
    }
}
