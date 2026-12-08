package br.unifor.missaomarte.gdx.rede;

import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoDoServidor;
import br.unifor.missaomarte.aplicacao.servidor.Resposta;
import org.junit.jupiter.api.Test;

import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tradução de status + corpo em Resposta, sem rede (o envio pelo Gdx.net fica de fora). */
class ServidorHttpConversaoTest {

    private static final Function<String, String> ECO = corpo -> corpo;

    @Test
    void status2xxConverteOCorpo() {
        Resposta<String> r = ServidorHttp.converter(201, "{}", true, ECO);
        assertTrue(r.isSucesso());
        assertEquals("{}", r.getValor());
    }

    @Test
    void corpoInesperadoNoSucessoViraErroSemDerrubarOJogo() {
        Resposta<String> r = ServidorHttp.converter(200, "lixo", false, corpo -> {
            throw new IllegalArgumentException("formato");
        });
        assertFalse(r.isSucesso());
        assertEquals("Resposta inesperada do servidor.", r.getMensagem());
    }

    @Test
    void erro401EmRotaProtegidaESessaoExpirada() {
        Resposta<String> r = ServidorHttp.converter(401, "{\"detail\":\"Token ausente\"}", true, ECO);
        assertTrue(r.isNaoAutorizado());
    }

    /** No login, 401 é senha errada: mostra a mensagem do servidor e não mexe na sessão. */
    @Test
    void erro401NoLoginEMensagemDeCredenciais() {
        Resposta<String> r = ServidorHttp.converter(401, "{\"detail\":\"Usuário ou senha inválidos.\"}", false, ECO);
        assertFalse(r.isNaoAutorizado());
        assertEquals("Usuário ou senha inválidos.", r.getMensagem());
    }

    /** O Gdx.net do desktop entrega status -1 quando o servidor está desligado. */
    @Test
    void statusSemRespostaESemConexao() {
        assertEquals(ServidorHttp.SEM_CONEXAO, ServidorHttp.converter(-1, null, true, ECO).getMensagem());
        assertEquals(ServidorHttp.SEM_CONEXAO, ServidorHttp.converter(0, "", false, ECO).getMensagem());
    }

    @Test
    void enderecoSemBarraNoFim() {
        assertEquals("http://localhost:8080", new ServidorHttp("http://localhost:8080/").getEnderecoBase());
    }

    /** O adaptador pergunta o endereço a cada requisição: trocar o servidor vale na hora, sem recriá-lo. */
    @Test
    void enderecoEConsultadoACadaUso() {
        ConfiguracaoDoServidor[] emUso = {ConfiguracaoDoServidor.LOCAL};
        ServidorHttp servidor = new ServidorHttp(() -> emUso[0]);
        assertEquals("http://localhost:8080", servidor.getEnderecoBase());
        emUso[0] = new ConfiguracaoDoServidor("jogo.exemplo.com", 443, true);
        assertEquals("https://jogo.exemplo.com:443", servidor.getEnderecoBase());
    }
}
