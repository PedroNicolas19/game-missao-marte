package br.unifor.missaomarte.servidor.partida;

import br.unifor.missaomarte.servidor.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/partidas e GET /api/partidas/minhas. */
class PartidaApiTest extends ApiTestBase {

    @Autowired
    private RepositorioPartidas partidas;

    @Test
    void registraPartidaEDevolve201() throws Exception {
        String token = cadastrarEEntrar("Levi");
        registrar(token, partida("MEDIO", "VITORIA", 58, 40, 37))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.dificuldade").value("MEDIO"))
                .andExpect(jsonPath("$.resultado").value("VITORIA"))
                .andExpect(jsonPath("$.pontuacao").value(58))
                .andExpect(jsonPath("$.duracaoSegundos").value(40))
                .andExpect(jsonPath("$.movimentos").value(37))
                .andExpect(jsonPath("$.dataHora").isString());
    }

    @Test
    void derrotaComPontuacaoNegativaTambemERegistrada() throws Exception {
        registrar(cadastrarEEntrar("Levi"), partida("DIFICIL", "DERROTA", -12, 30, 12))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pontuacao").value(-12));
    }

    /** O usuário vem do token: um "usuario" no corpo, apontando para outro jogador, é ignorado. */
    @Test
    void usuarioDoCorpoEIgnorado() throws Exception {
        String tokenLevi = cadastrarEEntrar("Levi");
        String tokenPedro = cadastrarEEntrar("Pedro");
        String corpo = "{\"usuario\":\"Pedro\",\"usuarioId\":2,\"dificuldade\":\"FACIL\",\"resultado\":\"VITORIA\","
                + "\"pontuacao\":10,\"duracaoSegundos\":5,\"movimentos\":5}";
        registrar(tokenLevi, corpo).andExpect(status().isCreated());

        getComToken("/api/partidas/minhas", tokenPedro).andExpect(jsonPath("$", hasSize(0)));
        getComToken("/api/partidas/minhas", tokenLevi).andExpect(jsonPath("$", hasSize(1)));
        assertEquals("levi", partidas.findAll().get(0).getUsuario().getNomeNormalizado());
    }

    @Test
    void enumInvalidoDevolve400ComOCampo() throws Exception {
        String token = cadastrarEEntrar("Levi");
        registrar(token, partida("IMPOSSIVEL", "VITORIA", 10, 10, 10))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("dificuldade"));
        registrar(token, partida("MEDIO", "ABORTADA", 10, 10, 10))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("resultado"));
    }

    @Test
    void valoresForaDaFaixaDevolvem400() throws Exception {
        String token = cadastrarEEntrar("Levi");
        registrar(token, partida("MEDIO", "VITORIA", 100001, 10, 10))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros[0].campo").value("pontuacao"));
        registrar(token, partida("MEDIO", "VITORIA", -100001, 10, 10))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros[0].campo").value("pontuacao"));
        registrar(token, partida("MEDIO", "VITORIA", 10, 86401, 10))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros[0].campo").value("duracaoSegundos"));
        registrar(token, partida("MEDIO", "VITORIA", 10, -1, 10))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros[0].campo").value("duracaoSegundos"));
        registrar(token, partida("MEDIO", "VITORIA", 10, 10, 100001))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros[0].campo").value("movimentos"));
    }

    /** Com int, o campo ausente viraria 0 e passaria; com Integer + @NotNull, é 400. */
    @Test
    void campoAusenteDevolve400EmVezDeVirarZero() throws Exception {
        String token = cadastrarEEntrar("Levi");
        registrar(token, "{\"dificuldade\":\"MEDIO\",\"resultado\":\"VITORIA\",\"duracaoSegundos\":5,\"movimentos\":5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[*].campo", hasItem("pontuacao")));
        assertEquals(0, partidas.count());
    }

    @Test
    void jsonMalformadoDevolve400SemDetalhesInternos() throws Exception {
        registrar(cadastrarEEntrar("Levi"), "{\"dificuldade\":")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O corpo da requisição não é um JSON válido."));
    }

    @Test
    void historicoMostraSoAsPartidasDoDonoDaMaisRecenteParaAMaisAntiga() throws Exception {
        String levi = cadastrarEEntrar("Levi");
        String pedro = cadastrarEEntrar("Pedro");
        registrar(levi, partida("FACIL", "VITORIA", 1, 1, 1));
        registrar(pedro, partida("MEDIO", "VITORIA", 99, 1, 1));
        registrar(levi, partida("FACIL", "DERROTA", 2, 2, 2));
        registrar(levi, partida("FACIL", "VITORIA", 3, 3, 3));

        getComToken("/api/partidas/minhas", levi)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].pontuacao").value(3))
                .andExpect(jsonPath("$[1].pontuacao").value(2))
                .andExpect(jsonPath("$[2].pontuacao").value(1));
    }

    @Test
    void historicoEPaginado() throws Exception {
        String token = cadastrarEEntrar("Levi");
        for (int i = 1; i <= 5; i++) {
            registrar(token, partida("FACIL", "VITORIA", i, i, i));
        }
        getComToken("/api/partidas/minhas?pagina=0&tamanho=2", token)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].pontuacao").value(5));
        getComToken("/api/partidas/minhas?pagina=2&tamanho=2", token)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].pontuacao").value(1));
    }

    @Test
    void tamanhoDePaginaAcimaDe50Devolve400() throws Exception {
        getComToken("/api/partidas/minhas?tamanho=51", cadastrarEEntrar("Levi"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("tamanho"));
    }
}
