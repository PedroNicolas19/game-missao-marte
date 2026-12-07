package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.RegistroRanking;
import org.junit.jupiter.api.Test;

import java.util.List;

import static br.unifor.missaomarte.DadosDeTeste.registro;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do ranking vistas pelo serviço que as telas gráficas usam, com o
 * repositório em memória (sem arquivo e sem janela).
 */
class ServicoRankingRegrasTest {

    private final RepositorioRankingEmMemoria repositorio = new RepositorioRankingEmMemoria();
    private final ServicoRanking servico = new ServicoRanking(repositorio);

    @Test
    void pontuacaoZeroOuNegativaNaoEntra() {
        assertFalse(servico.registrar(registro("Zero", 0)).entrouNoTop());
        assertFalse(servico.registrar(registro("Negativo", -3)).entrouNoTop());
        assertTrue(repositorio.salvos.isEmpty());
    }

    @Test
    void consultaDevolveMaiorPontuacaoPrimeiro() {
        servico.registrar(registro("Bia", 20));
        servico.registrar(registro("Caio", 50));
        servico.registrar(registro("Ana", 35));

        List<RegistroRanking> top = servico.consultar().getRegistros();

        assertEquals(List.of("Caio", "Ana", "Bia"), top.stream().map(RegistroRanking::nome).toList());
    }

    @Test
    void comListaCheiaSoEntraQuemSuperaOPior() {
        for (int pontos : new int[] {10, 20, 30, 40, 50}) {
            servico.registrar(registro("P" + pontos, pontos));
        }

        assertFalse(servico.registrar(registro("Empate", 10)).entrouNoTop(), "empatar com o pior não basta");
        assertTrue(servico.registrar(registro("Melhor", 11)).entrouNoTop());

        List<RegistroRanking> top = servico.consultar().getRegistros();
        assertEquals(5, top.size());
        assertEquals("Melhor", top.get(4).nome(), "o antigo pior (10) saiu");
    }

    @Test
    void limparApagaORanking() throws FalhaNoRankingException {
        servico.registrar(registro("Ana", 30));

        servico.limpar();

        assertTrue(servico.consultar().isVazio());
    }
}
