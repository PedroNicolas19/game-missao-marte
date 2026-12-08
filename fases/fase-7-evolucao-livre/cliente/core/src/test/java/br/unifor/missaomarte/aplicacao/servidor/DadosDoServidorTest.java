package br.unifor.missaomarte.aplicacao.servidor;

import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.aplicacao.RepositorioRanking;
import br.unifor.missaomarte.aplicacao.ServicoRanking;
import br.unifor.missaomarte.dominio.Asteroide;
import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Direcao;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.Professor;
import br.unifor.missaomarte.dominio.RegistroRanking;
import br.unifor.missaomarte.dominio.StatusMissao;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static br.unifor.missaomarte.DadosDeTeste.missaoVazia;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tipos de apoio da porta ServidorDoJogo: partida concluída, sessão, respostas e estado de carga. */
class DadosDoServidorTest {

    private final Clock relogio = Clock.fixed(Instant.parse("2026-12-01T13:00:00Z"), ZoneOffset.UTC);

    /** Ranking local em memória: o envio ao servidor não usa o ranking local. */
    private static final class RankingEmMemoria implements RepositorioRanking {
        private final List<RegistroRanking> registros = new ArrayList<>();

        @Override
        public List<RegistroRanking> carregar() { return new ArrayList<>(registros); }

        @Override
        public void salvar(List<RegistroRanking> novos) { registros.clear(); registros.addAll(novos); }

        @Override
        public void limpar() { registros.clear(); }
    }

    private Partida partida(Missao missao) {
        return new Partida("Ana", Dificuldade.DIFICIL, missao, new ServicoRanking(new RankingEmMemoria()), relogio);
    }

    @Test
    void partidaVencidaViraPartidaConcluidaComVitoria() {
        Missao missao = missaoVazia(3, 20);
        missao.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(1, 0)));
        Partida partida = partida(missao);
        partida.mover(Direcao.DIREITA);
        partida.embarcar();
        partida.mover(Direcao.ESQUERDA);

        PartidaConcluida concluida = PartidaConcluida.de(partida);

        assertEquals(new PartidaConcluida(Dificuldade.DIFICIL, ResultadoPartida.VITORIA, missao.getPontos(), 0, 2),
                concluida);
    }

    @Test
    void partidaPerdidaViraPartidaConcluidaComDerrota() {
        Missao missao = missaoVazia(3, 20);
        missao.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(3, 3)));
        missao.adicionarAsteroide(new Asteroide(new Posicao(0, 1)));
        Partida partida = partida(missao);
        for (int i = 0; i < 10 && missao.isEmAndamento(); i++) {
            partida.mover(i % 2 == 0 ? Direcao.BAIXO : Direcao.CIMA);
        }
        assertEquals(StatusMissao.FRACASSADA, missao.getStatus());

        assertEquals(ResultadoPartida.DERROTA, PartidaConcluida.de(partida).resultado());
    }

    @Test
    void partidaEmAndamentoOuAbortadaNaoPodeSerEnviada() {
        Missao emAndamento = missaoVazia(3, 20);
        emAndamento.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(2, 2)));
        assertThrows(IllegalStateException.class, () -> PartidaConcluida.de(partida(emAndamento)));

        Missao abortada = missaoVazia(3, 20);
        abortada.adicionarPassageiro(new Professor("Dr. Silva", new Posicao(2, 2)));
        Partida partida = partida(abortada);
        partida.abortar();
        assertThrows(IllegalStateException.class, () -> PartidaConcluida.de(partida));
    }

    @Test
    void toStringDaSessaoNaoMostraOToken() {
        Sessao sessao = new Sessao("Levi", "eyJ.token.secreto");
        assertTrue(sessao.toString().contains("Levi"));
        assertFalse(sessao.toString().contains("eyJ"), sessao.toString());
    }

    @Test
    void sessaoExigeNomeEToken() {
        assertThrows(NullPointerException.class, () -> new Sessao("Levi", null));
        assertThrows(NullPointerException.class, () -> new Sessao(null, "t"));
    }

    @Test
    void respostaDeSucessoTemValorESemMensagem() {
        Resposta<String> r = Resposta.sucesso("ok");
        assertTrue(r.isSucesso());
        assertFalse(r.isNaoAutorizado());
        assertEquals("ok", r.getValor());
        assertNull(r.getMensagem());
    }

    @Test
    void respostaDeErroTemMensagemENaoTemValor() {
        Resposta<String> r = Resposta.erro("Falhou.");
        assertFalse(r.isSucesso());
        assertFalse(r.isNaoAutorizado());
        assertEquals("Falhou.", r.getMensagem());
        assertThrows(IllegalStateException.class, r::getValor);
    }

    @Test
    void respostaNaoAutorizadaEUmErroComMarcaPropria() {
        Resposta<String> r = Resposta.naoAutorizado("Sessão expirada.");
        assertFalse(r.isSucesso());
        assertTrue(r.isNaoAutorizado());
        assertEquals("Sessão expirada.", r.getMensagem());
    }

    @Test
    void carregamentoComecaCarregandoEMudaConformeAResposta() {
        Carregamento<String> carga = new Carregamento<>();
        assertTrue(carga.isCarregando());

        carga.receber(Resposta.erro("Sem conexão."));
        assertTrue(carga.isErro());
        assertEquals("Sem conexão.", carga.getMensagem());
        assertFalse(carga.isNaoAutorizado());

        carga.iniciar();
        assertTrue(carga.isCarregando());
        assertNull(carga.getMensagem());

        carga.receber(Resposta.sucesso("dados"));
        assertTrue(carga.isPronto());
        assertEquals("dados", carga.getValor());
    }

    @Test
    void carregamentoGuardaQueOErroFoiNaoAutorizado() {
        Carregamento<String> carga = new Carregamento<>();
        carga.receber(Resposta.naoAutorizado("Sessão expirada."));
        assertTrue(carga.isErro());
        assertTrue(carga.isNaoAutorizado());
    }
}
