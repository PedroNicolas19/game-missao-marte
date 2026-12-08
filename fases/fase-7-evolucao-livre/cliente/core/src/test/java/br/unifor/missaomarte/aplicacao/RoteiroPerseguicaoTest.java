package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.StatusMissao;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Partidas inteiras no modo Perseguição, com a semente 4 (a mesma do roteiro do
 * modo clássico). Sem sorteio durante a partida, o roteiro é sempre o mesmo.
 */
class RoteiroPerseguicaoTest {

    /** Vitória sem colisão no Médio, achada por busca em largura (tutorial, seção 3). */
    static final String TECLAS_VITORIA = "WAAAAAEWWWDDDDDDDESDEDESSSSSDEWWAAAAA";

    private static Partida partida(Dificuldade dificuldade, ModoDeJogo modo) {
        Missao missao = new FabricaMissao(new Random(RoteiroComSementeTest.SEMENTE))
                .criar(dificuldade, new Mapa(5), modo);
        return new Partida("Roteiro", dificuldade, modo, missao,
                new ServicoRanking(new RepositorioRankingEmMemoria()),
                Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC));
    }

    private static int jogar(Partida partida, String teclas) {
        int colisoes = 0;
        for (char tecla : teclas.toCharArray()) {
            if (!partida.getMissao().isEmAndamento()) {
                break;
            }
            if (partida.executar(acao(tecla)).contem(OcorrenciaTurno.COLISAO)) {
                colisoes++;
            }
        }
        return colisoes;
    }

    @Test
    void vitoriaSemColisaoNoMedio() {
        Partida partida = partida(Dificuldade.MEDIO, ModoDeJogo.PERSEGUICAO);
        assertEquals(0, jogar(partida, TECLAS_VITORIA));
        Missao missao = partida.getMissao();
        assertEquals(StatusMissao.CUMPRIDA, missao.getStatus());
        assertEquals(3, missao.getNave().getVidas());
        assertEquals(32, missao.getMovimentos());
        assertEquals(58, missao.getPontos());
        assertEquals(ModoDeJogo.PERSEGUICAO, partida.getModo());
    }

    @Test
    void oRoteiroDoModoClassicoPerdeNoDificilComPerseguidores() {
        // No modo clássico este roteiro é do Médio; aqui mostra que os inimigos mudaram de fato.
        Partida partida = partida(Dificuldade.DIFICIL, ModoDeJogo.PERSEGUICAO);
        assertTrue(jogar(partida, RoteiroComSementeTest.TECLAS) >= 2);
        assertEquals(StatusMissao.FRACASSADA, partida.getMissao().getStatus());
        assertEquals(0, partida.getMissao().getNave().getVidas());
    }

    @Test
    void partidaSemModoInformadoEClassica() {
        Missao missao = new FabricaMissao(new Random(1)).criar(Dificuldade.FACIL, new Mapa(5));
        Partida partida = new Partida("Ana", Dificuldade.FACIL, missao,
                new ServicoRanking(new RepositorioRankingEmMemoria()), Clock.systemUTC());
        assertEquals(ModoDeJogo.CLASSICO, partida.getModo());
    }

    private static Acao acao(char tecla) {
        switch (tecla) {
            case 'W': return Acao.CIMA;
            case 'S': return Acao.BAIXO;
            case 'A': return Acao.ESQUERDA;
            case 'D': return Acao.DIREITA;
            case 'E': return Acao.EMBARCAR;
            default: throw new IllegalArgumentException("tecla fora do roteiro: " + tecla);
        }
    }
}
