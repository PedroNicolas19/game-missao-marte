package br.unifor.missaomarte.gdx.rede;

import br.unifor.missaomarte.aplicacao.servidor.LinhaRankingGlobal;
import br.unifor.missaomarte.aplicacao.servidor.PartidaConcluida;
import br.unifor.missaomarte.aplicacao.servidor.PartidaRegistrada;
import br.unifor.missaomarte.aplicacao.servidor.ResultadoPartida;
import br.unifor.missaomarte.aplicacao.servidor.Sessao;
import br.unifor.missaomarte.dominio.Dificuldade;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Conversão de JSON sem rede nem janela (o JsonReader e o JsonWriter do libGDX são Java puro). */
class JsonDoServidorTest {

    private static JsonValue ler(String json) {
        return new JsonReader().parse(json);
    }

    @Test
    void credenciaisViramJsonValido() {
        JsonValue json = ler(JsonDoServidor.credenciais("Levi", "senha-forte-1"));
        assertEquals("Levi", json.getString("nome"));
        assertEquals("senha-forte-1", json.getString("senha"));
        assertEquals(2, json.size);
    }

    /** Montado por concatenação, a"b\c quebraria a estrutura (ou injetaria campos). */
    @Test
    void aspasEBarrasNaSenhaNaoQuebramAEstrutura() {
        String senha = "a\"b\\c\",\"admin\":true";
        String texto = JsonDoServidor.credenciais("Levi", senha);
        JsonValue json = ler(texto);
        assertEquals(senha, json.getString("senha"));
        assertEquals(2, json.size, "nenhum campo injetado: " + texto);
        assertTrue(texto.contains("a\\\"b\\\\c"), texto);
    }

    @Test
    void partidaViraJsonComNumerosSemAspasInclusiveNegativos() {
        String texto = JsonDoServidor.partida(
                new PartidaConcluida(Dificuldade.FACIL, ResultadoPartida.DERROTA, -12, 33, 7));
        assertTrue(texto.contains("\"pontuacao\":-12"), texto);
        assertTrue(texto.contains("\"duracaoSegundos\":33"), texto);
        assertTrue(texto.contains("\"movimentos\":7"), texto);
        JsonValue json = ler(texto);
        assertEquals("FACIL", json.getString("dificuldade"));
        assertEquals("DERROTA", json.getString("resultado"));
        assertEquals(-12, json.getInt("pontuacao"));
    }

    @Test
    void leSessaoDoLogin() {
        Sessao sessao = JsonDoServidor.lerSessao(
                "{\"token\":\"abc.def.ghi\",\"tipo\":\"Bearer\",\"expiraEm\":\"2026-12-01T15:00:00Z\",\"nome\":\"Levi\"}",
                "levi");
        assertEquals("Levi", sessao.nome(), "nome como foi cadastrado, e não como foi digitado");
        assertEquals("abc.def.ghi", sessao.token());
    }

    @Test
    void loginSemTokenEErro() {
        assertThrows(JsonDoServidor.RespostaInvalidaException.class,
                () -> JsonDoServidor.lerSessao("{\"tipo\":\"Bearer\"}", "Levi"));
        assertThrows(JsonDoServidor.RespostaInvalidaException.class,
                () -> JsonDoServidor.lerSessao("<html>oi</html>", "Levi"));
        assertThrows(JsonDoServidor.RespostaInvalidaException.class,
                () -> JsonDoServidor.lerSessao("", "Levi"));
    }

    @Test
    void leNomeCadastrado() {
        assertEquals("Levi", JsonDoServidor.lerNomeCadastrado("{\"id\":1,\"nome\":\"Levi\"}", "x"));
    }

    @Test
    void leRanking() {
        List<LinhaRankingGlobal> linhas = JsonDoServidor.lerRanking("[{\"posicao\":1,\"nome\":\"Levi\",\"pontuacao\":58,"
                + "\"dificuldade\":\"MEDIO\",\"duracaoSegundos\":10,\"movimentos\":32,\"dataHora\":\"2026-12-01T12:00:00Z\"},"
                + "{\"posicao\":2,\"nome\":\"Pedro\",\"pontuacao\":40,\"dificuldade\":\"DIFICIL\",\"duracaoSegundos\":20,"
                + "\"movimentos\":9,\"dataHora\":\"2026-12-01T12:05:00Z\"}]");
        assertEquals(List.of(
                new LinhaRankingGlobal(1, "Levi", 58, Dificuldade.MEDIO, 10, 32),
                new LinhaRankingGlobal(2, "Pedro", 40, Dificuldade.DIFICIL, 20, 9)), linhas);
    }

    @Test
    void leHistorico() {
        List<PartidaRegistrada> partidas = JsonDoServidor.lerHistorico("[{\"id\":7,\"dificuldade\":\"FACIL\","
                + "\"resultado\":\"DERROTA\",\"pontuacao\":-3,\"duracaoSegundos\":12,\"movimentos\":4,"
                + "\"dataHora\":\"2026-12-01T23:49:46.509Z\"}]");
        assertEquals(1, partidas.size());
        PartidaRegistrada p = partidas.get(0);
        assertEquals(ResultadoPartida.DERROTA, p.resultado());
        assertEquals(-3, p.pontuacao());
        assertEquals(Instant.parse("2026-12-01T23:49:46.509Z"), p.dataHora());
    }

    @Test
    void listasVaziasViramListasVazias() {
        assertTrue(JsonDoServidor.lerRanking("[]").isEmpty());
        assertTrue(JsonDoServidor.lerHistorico("[]").isEmpty());
    }

    @Test
    void rankingQueNaoELista() {
        assertThrows(JsonDoServidor.RespostaInvalidaException.class, () -> JsonDoServidor.lerRanking("{\"a\":1}"));
    }

    // ------------------------------------------------------------ mensagens de erro

    @Test
    void mensagemDoPrimeiroErroDeCampo() {
        String corpo = "{\"status\":400,\"detail\":\"Um ou mais campos são inválidos.\",\"erros\":["
                + "{\"campo\":\"nome\",\"mensagem\":\"O nome deve ter de 3 a 20 caracteres.\"},"
                + "{\"campo\":\"senha\",\"mensagem\":\"A senha deve ter pelo menos 8 caracteres.\"}]}";
        assertEquals("O nome deve ter de 3 a 20 caracteres.", JsonDoServidor.mensagemDeErro(400, corpo));
    }

    @Test
    void semErroDeCampoUsaODetail() {
        assertEquals("Esse nome já está em uso.",
                JsonDoServidor.mensagemDeErro(409, "{\"status\":409,\"detail\":\"Esse nome já está em uso.\"}"));
    }

    @Test
    void semProblemDetailUsaTextoPadraoPorCodigo() {
        assertEquals("Sessão expirada. Entre novamente.", JsonDoServidor.mensagemDeErro(401, ""));
        assertEquals("O servidor está com problemas. Tente novamente mais tarde.",
                JsonDoServidor.mensagemDeErro(503, null));
        assertEquals("Resposta inesperada do servidor (código 418).", JsonDoServidor.mensagemDeErro(418, "{}"));
    }

    /** Uma página HTML (de um proxy, por exemplo) não aparece na tela: vira o texto padrão. */
    @Test
    void corpoQueNaoEJsonNaoVaza() {
        String html = "<html><body>java.lang.NullPointerException at Servidor.java:42</body></html>";
        String mensagem = JsonDoServidor.mensagemDeErro(500, html);
        assertEquals("O servidor está com problemas. Tente novamente mais tarde.", mensagem);
    }

    @Test
    void leOStatusDaSaude() {
        assertEquals("ok", JsonDoServidor.lerSaude("{\"status\":\"ok\"}"));
        assertThrows(JsonDoServidor.RespostaInvalidaException.class, () -> JsonDoServidor.lerSaude("{}"));
        assertThrows(JsonDoServidor.RespostaInvalidaException.class, () -> JsonDoServidor.lerSaude("<html></html>"));
    }

    @Test
    void vazioFazOPapelDoIsBlank() {
        assertTrue(JsonDoServidor.vazio(null));
        assertTrue(JsonDoServidor.vazio(""));
        assertTrue(JsonDoServidor.vazio(" \t\n"));
        assertEquals(false, JsonDoServidor.vazio(" x "));
    }
}
