package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoDoServidor;
import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoInvalidaException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Formulário da configuração do servidor: caracteres, limites, definir texto e montar com validação. */
class FormularioDeServidorTest {

    private static void digitar(FormularioDeServidor f, String texto) {
        for (char c : texto.toCharArray()) {
            f.digitar(c);
        }
    }

    private static FormularioDeServidor vazio() {
        FormularioDeServidor f = new FormularioDeServidor();
        f.definirTexto(FormularioDeServidor.Campo.ENDERECO, "");
        f.definirTexto(FormularioDeServidor.Campo.PORTA, "");
        return f;
    }

    @Test
    void preencheComAConfiguracaoEmUso() {
        FormularioDeServidor f = new FormularioDeServidor();
        f.preencherCom(new ConfiguracaoDoServidor("10.0.2.2", 8080, true));
        assertEquals("10.0.2.2", f.getEndereco());
        assertEquals("8080", f.getPorta());
        assertTrue(f.isHttps());
    }

    @Test
    void enderecoAceitaSoLetrasNumerosPontoEHifen() {
        FormularioDeServidor f = vazio();
        for (char c : "Jogo-1.exemplo".toCharArray()) {
            assertTrue(f.digitar(c), "deveria aceitar " + c);
        }
        for (char c : "/:@ _?ã".toCharArray()) {
            assertFalse(f.digitar(c), "deveria recusar " + c);
        }
        assertEquals("Jogo-1.exemplo", f.getEndereco());
    }

    @Test
    void portaAceitaAteCincoDigitos() {
        FormularioDeServidor f = vazio();
        f.selecionar(FormularioDeServidor.Campo.PORTA);
        assertFalse(f.digitar('a'));
        digitar(f, "1234567");
        assertEquals("12345", f.getPorta());
    }

    @Test
    void enderecoParaNoLimiteDoDns() {
        FormularioDeServidor f = vazio();
        StringBuilder longo = new StringBuilder();
        for (int i = 0; i < 300; i++) {
            longo.append('a');
        }
        digitar(f, longo.toString());
        assertEquals(ConfiguracaoDoServidor.ENDERECO_MAXIMO, f.getEndereco().length());
    }

    @Test
    void campoHttpsNaoRecebeTextoEAlternaPorComando() {
        FormularioDeServidor f = vazio();
        f.selecionar(FormularioDeServidor.Campo.HTTPS);
        assertFalse(f.digitar('x'));
        assertFalse(f.isHttps());
        f.alternarHttps();
        assertTrue(f.isHttps());
    }

    @Test
    void definirTextoAplicaAsMesmasRegrasDaDigitacao() {
        FormularioDeServidor f = vazio();
        // ":" e "/" são descartados, como seriam no teclado; a validação fica para o montar().
        assertEquals(16, f.definirTexto(FormularioDeServidor.Campo.ENDERECO, "http://192.168.0.10/"));
        assertEquals("http192.168.0.10", f.getEndereco());
        assertEquals(3, f.definirTexto(FormularioDeServidor.Campo.PORTA, "80a8x"));
        assertEquals("808", f.getPorta());
        // definirTexto substitui o conteúdo e não muda o campo ativo.
        assertEquals(FormularioDeServidor.Campo.ENDERECO, f.getCampoAtivo());
        f.definirTexto(FormularioDeServidor.Campo.ENDERECO, "localhost");
        assertEquals("localhost", f.getEndereco());
    }

    @Test
    void apagarRemoveOUltimoCaractereDoCampoAtivo() {
        FormularioDeServidor f = vazio();
        digitar(f, "abc");
        f.apagar();
        assertEquals("ab", f.getEndereco());
    }

    @Test
    void camposCirculamParaFrenteEParaTras() {
        FormularioDeServidor f = vazio();
        f.proximoCampo();
        assertEquals(FormularioDeServidor.Campo.PORTA, f.getCampoAtivo());
        f.proximoCampo();
        f.proximoCampo();
        assertEquals(FormularioDeServidor.Campo.ENDERECO, f.getCampoAtivo());
        f.campoAnterior();
        assertEquals(FormularioDeServidor.Campo.HTTPS, f.getCampoAtivo());
    }

    @Test
    void montarDevolveAConfiguracaoValidada() {
        FormularioDeServidor f = vazio();
        f.definirTexto(FormularioDeServidor.Campo.ENDERECO, "192.168.0.10");
        f.definirTexto(FormularioDeServidor.Campo.PORTA, "8080");
        assertEquals(new ConfiguracaoDoServidor("192.168.0.10", 8080, false), f.montar());
    }

    @Test
    void montarRecusaEnderecoVazioIpInvalidoEPortaForaDaFaixa() {
        FormularioDeServidor f = vazio();
        f.definirTexto(FormularioDeServidor.Campo.PORTA, "8080");
        assertThrows(ConfiguracaoInvalidaException.class, f::montar);

        f.definirTexto(FormularioDeServidor.Campo.ENDERECO, "192.168.0.300");
        assertThrows(ConfiguracaoInvalidaException.class, f::montar);

        f.definirTexto(FormularioDeServidor.Campo.ENDERECO, "localhost");
        f.definirTexto(FormularioDeServidor.Campo.PORTA, "70000");
        assertThrows(ConfiguracaoInvalidaException.class, f::montar);
        f.definirTexto(FormularioDeServidor.Campo.PORTA, "");
        assertThrows(ConfiguracaoInvalidaException.class, f::montar);
    }
}
