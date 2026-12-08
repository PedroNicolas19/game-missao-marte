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
 * Roteiro reproduzível (desafio opcional 6): com a semente 4, dificuldade Médio e
 * mapa 11 x 11, esta sequência de teclas produz duas colisões e termina em vitória.
 *
 * É o mesmo cenário da primeira partida aberta com
 * {@code gradlew :lwjgl3:run -Dmissaomarte.semente=4}; o roteiro de validação do
 * tutorial digita estas teclas no jogo. Os inimigos sorteiam uma direção por
 * turno, independentemente do que o jogador faz, por isso o resultado só depende
 * da semente e da sequência.
 */
class RoteiroComSementeTest {

    static final long SEMENTE = 4;
    static final String TECLAS = "SSDDDDDEWWWWWAEAEWAESSSAAAAAAAESDDDDD";

    @Test
    void duasColisoesEVitoria() {
        Missao missao = new FabricaMissao(new Random(SEMENTE)).criar(Dificuldade.MEDIO, new Mapa(5));
        Partida partida = new Partida("Roteiro", Dificuldade.MEDIO, missao,
                new ServicoRanking(new RepositorioRankingEmMemoria()),
                Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneOffset.UTC));

        int colisoes = 0;
        ResultadoTurno ultimo = null;
        for (char tecla : TECLAS.toCharArray()) {
            ultimo = partida.executar(acao(tecla));
            if (ultimo.contem(OcorrenciaTurno.COLISAO)) {
                colisoes++;
            }
        }

        assertEquals(2, colisoes);
        assertTrue(ultimo.contem(OcorrenciaTurno.VITORIA), "o último turno é a vitória");
        assertEquals(StatusMissao.CUMPRIDA, missao.getStatus());
        assertEquals(1, missao.getNave().getVidas());
        assertEquals(58, missao.getPontos());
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
