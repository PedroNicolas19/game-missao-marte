package br.unifor.missaomarte.servidor.ranking;

import br.unifor.missaomarte.servidor.ApiTestBase;
import br.unifor.missaomarte.servidor.partida.Dificuldade;
import br.unifor.missaomarte.servidor.partida.Partida;
import br.unifor.missaomarte.servidor.partida.RepositorioPartidas;
import br.unifor.missaomarte.servidor.partida.Resultado;
import br.unifor.missaomarte.servidor.usuario.RepositorioUsuarios;
import br.unifor.missaomarte.servidor.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /api/ranking. As partidas são gravadas direto pelo repositório, com data e
 * hora escolhidas, para testar os desempates sem depender do relógio.
 */
class RankingApiTest extends ApiTestBase {

    private static final Instant T0 = Instant.parse("2026-11-30T12:00:00Z");

    @Autowired
    private RepositorioUsuarios usuarios;
    @Autowired
    private RepositorioPartidas partidas;

    private String token;

    @BeforeEach
    void entrar() throws Exception {
        token = cadastrarEEntrar("Consulta");
    }

    private Usuario jogador(String nome) {
        return usuarios.save(new Usuario(nome, "$2a$10$hash-qualquer-de-teste", T0));
    }

    private void partida(Usuario u, Resultado resultado, int pontos, int duracao, int minutosDepois) {
        partidas.save(new Partida(u, Dificuldade.MEDIO, resultado, pontos, duracao, 10,
                T0.plusSeconds(60L * minutosDepois)));
    }

    @Test
    void rankingVazio() throws Exception {
        getComToken("/api/ranking", token).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void umaLinhaPorJogadorComAMelhorPontuacao() throws Exception {
        Usuario levi = jogador("Levi");
        Usuario pedro = jogador("Pedro");
        partida(levi, Resultado.VITORIA, 30, 50, 1);
        partida(levi, Resultado.VITORIA, 80, 50, 2);
        partida(levi, Resultado.VITORIA, 50, 50, 3);
        partida(pedro, Resultado.VITORIA, 60, 50, 4);

        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].posicao").value(1))
                .andExpect(jsonPath("$[0].nome").value("Levi"))
                .andExpect(jsonPath("$[0].pontuacao").value(80))
                .andExpect(jsonPath("$[1].nome").value("Pedro"))
                .andExpect(jsonPath("$[1].pontuacao").value(60));
    }

    @Test
    void derrotasEPontuacaoNaoPositivaFicamFora() throws Exception {
        Usuario levi = jogador("Levi");
        Usuario pedro = jogador("Pedro");
        Usuario leo = jogador("Leo");
        partida(levi, Resultado.DERROTA, 500, 10, 1);
        partida(pedro, Resultado.VITORIA, 0, 10, 2);
        partida(leo, Resultado.VITORIA, -5, 10, 3);
        partida(levi, Resultado.VITORIA, 20, 10, 4);

        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Levi"))
                .andExpect(jsonPath("$[0].pontuacao").value(20));
    }

    @Test
    void empateNaPontuacaoGanhaQuemLevouMenosTempo() throws Exception {
        partida(jogador("Lento"), Resultado.VITORIA, 50, 90, 1);
        partida(jogador("Rapido"), Resultado.VITORIA, 50, 30, 2);

        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$[0].nome").value("Rapido"))
                .andExpect(jsonPath("$[1].nome").value("Lento"));
    }

    @Test
    void empateEmPontuacaoETempoGanhaAPartidaMaisAntiga() throws Exception {
        Usuario novo = jogador("Novo");
        Usuario antigo = jogador("Antigo");
        partida(novo, Resultado.VITORIA, 50, 30, 10);
        partida(antigo, Resultado.VITORIA, 50, 30, 5);

        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$[0].nome").value("Antigo"))
                .andExpect(jsonPath("$[1].nome").value("Novo"));
    }

    /** Dentro do mesmo jogador vale o mesmo desempate: a linha dele é a vitória mais rápida. */
    @Test
    void melhorPartidaDoJogadorUsaOMesmoDesempate() throws Exception {
        Usuario levi = jogador("Levi");
        partida(levi, Resultado.VITORIA, 50, 90, 1);
        partida(levi, Resultado.VITORIA, 50, 20, 2);

        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].duracaoSegundos").value(20));
    }

    @Test
    void limiteDeDezLinhas() throws Exception {
        for (int i = 1; i <= 12; i++) {
            partida(jogador("Jogador" + i), Resultado.VITORIA, i * 10, 10, i);
        }
        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].pontuacao").value(120))
                .andExpect(jsonPath("$[9].posicao").value(10))
                .andExpect(jsonPath("$[9].pontuacao").value(30));
    }

    @Test
    void rankingNaoTrazDadosSensiveis() throws Exception {
        partida(jogador("Levi"), Resultado.VITORIA, 50, 10, 1);
        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$[0].id").doesNotExist())
                .andExpect(jsonPath("$[0].usuario").doesNotExist())
                .andExpect(content().string(not(containsString("hash"))))
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    /** Ponta a ponta pela API: a vitória enviada aparece no ranking. */
    @Test
    void vitoriaEnviadaPelaApiApareceNoRanking() throws Exception {
        registrar(token, partida("DIFICIL", "VITORIA", 77, 41, 33)).andExpect(status().isCreated());
        getComToken("/api/ranking", token)
                .andExpect(jsonPath("$[0].nome").value("Consulta"))
                .andExpect(jsonPath("$[0].dificuldade").value("DIFICIL"))
                .andExpect(jsonPath("$[0].pontuacao").value(77));
    }
}
