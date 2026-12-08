package br.unifor.missaomarte.aplicacao.servidor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Objeto de valor do endereço do servidor: validação na criação, URL, redes privadas e aviso de HTTP. */
class ConfiguracaoDoServidorTest {

    private static void recusa(String endereco) {
        assertThrows(ConfiguracaoInvalidaException.class, () -> new ConfiguracaoDoServidor(endereco, 8080, false),
                "deveria recusar: " + endereco);
    }

    @Test
    void montaAUrlComProtocoloEnderecoEPorta() {
        assertEquals("http://localhost:8080", new ConfiguracaoDoServidor("localhost", 8080, false).url());
        assertEquals("https://jogo.exemplo.com:443", new ConfiguracaoDoServidor("jogo.exemplo.com", 443, true).url());
        assertEquals("http://192.168.0.10:9090", new ConfiguracaoDoServidor("192.168.0.10", 9090, false).url());
    }

    @Test
    void normalizaEspacosMaiusculasEPontoFinal() {
        ConfiguracaoDoServidor c = new ConfiguracaoDoServidor("  Jogo.Exemplo.COM. ", 80, false);
        assertEquals("jogo.exemplo.com", c.endereco());
    }

    @Test
    void recusaEnderecoVazioOuSoEspacos() {
        recusa("");
        recusa("   ");
        recusa(null);
    }

    @Test
    void recusaUrlCaminhoUsuarioEspacoEDoisPontosEmVezDeInterpretar() {
        recusa("http://x/a@b");
        recusa("http://localhost");
        recusa("localhost/api");
        recusa("usuario@servidor");
        recusa("meu servidor");
        recusa("localhost:8080");
        recusa("servidor_de_teste");
        recusa("servidor?x=1");
    }

    @Test
    void recusaNomeComRotuloVazioOuHifenNaPonta() {
        recusa("a..b");
        recusa(".exemplo.com");
        recusa("-exemplo.com");
        recusa("exemplo-.com");
    }

    @Test
    void recusaIpComOctetoAcimaDe255OuQuantidadeErrada() {
        recusa("256.1.1.1");
        recusa("192.168.0.300");
        recusa("10.0.2");
        recusa("1.2.3.4.5");
        recusa("1.2.3.");
        recusa("1234.1.1.1");
    }

    @Test
    void aceitaIpNosLimites() {
        assertEquals("0.0.0.0", new ConfiguracaoDoServidor("0.0.0.0", 1, false).endereco());
        assertEquals("255.255.255.255", new ConfiguracaoDoServidor("255.255.255.255", 65535, false).endereco());
    }

    @Test
    void recusaPortaForaDaFaixa() {
        assertThrows(ConfiguracaoInvalidaException.class, () -> new ConfiguracaoDoServidor("localhost", 0, false));
        assertThrows(ConfiguracaoInvalidaException.class, () -> new ConfiguracaoDoServidor("localhost", 65536, false));
        assertThrows(ConfiguracaoInvalidaException.class, () -> new ConfiguracaoDoServidor("localhost", -1, false));
    }

    @Test
    void lerPortaAceitaSoDigitosDentroDaFaixa() {
        assertEquals(8080, ConfiguracaoDoServidor.lerPorta("8080"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.lerPorta(""));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.lerPorta("80a"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.lerPorta("-80"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.lerPorta("123456"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.lerPorta(null));
    }

    @Test
    void deUrlLeProtocoloEnderecoEPorta() {
        assertEquals(new ConfiguracaoDoServidor("10.0.2.2", 8080, false), ConfiguracaoDoServidor.deUrl("http://10.0.2.2:8080"));
        assertEquals(new ConfiguracaoDoServidor("jogo.com", 8443, true), ConfiguracaoDoServidor.deUrl("HTTPS://jogo.com:8443/"));
    }

    @Test
    void deUrlSemPortaUsaADoProtocolo() {
        assertEquals(80, ConfiguracaoDoServidor.deUrl("http://jogo.com").porta());
        assertEquals(443, ConfiguracaoDoServidor.deUrl("https://jogo.com").porta());
    }

    @Test
    void deUrlRecusaOutroProtocoloCaminhoEUsuario() {
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.deUrl("ftp://jogo.com"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.deUrl("jogo.com:8080"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.deUrl("http://x/a@b"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.deUrl("http://user@jogo.com"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.deUrl("http://jogo.com:8080/api"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.deUrl("http://jogo.com:abc"));
        assertThrows(ConfiguracaoInvalidaException.class, () -> ConfiguracaoDoServidor.deUrl(null));
    }

    @Test
    void reconheceEstaMaquinaERedesPrivadas() {
        for (String endereco : new String[] {"localhost", "127.0.0.1", "10.0.2.2", "10.1.2.3", "172.16.0.1",
                "172.31.255.255", "192.168.0.10", "169.254.1.1"}) {
            assertTrue(new ConfiguracaoDoServidor(endereco, 8080, false).isLocalOuRedePrivada(), endereco);
        }
        for (String endereco : new String[] {"172.15.0.1", "172.32.0.1", "8.8.8.8", "192.169.0.1", "jogo.com"}) {
            assertFalse(new ConfiguracaoDoServidor(endereco, 8080, false).isLocalOuRedePrivada(), endereco);
        }
    }

    @Test
    void avisaSoQuandoHttpSaiDaRedeLocal() {
        assertNotNull(new ConfiguracaoDoServidor("jogo.com", 80, false).avisoDeHttp());
        assertNotNull(new ConfiguracaoDoServidor("8.8.8.8", 8080, false).avisoDeHttp());
        assertNull(new ConfiguracaoDoServidor("jogo.com", 443, true).avisoDeHttp());
        assertNull(new ConfiguracaoDoServidor("192.168.0.10", 8080, false).avisoDeHttp());
        assertNull(new ConfiguracaoDoServidor("localhost", 8080, false).avisoDeHttp());
    }

    @Test
    void igualdadePorValor() {
        assertEquals(new ConfiguracaoDoServidor("Localhost", 8080, false), ConfiguracaoDoServidor.LOCAL);
        assertEquals(ConfiguracaoDoServidor.LOCAL.hashCode(), new ConfiguracaoDoServidor("localhost", 8080, false).hashCode());
        assertNotEquals(ConfiguracaoDoServidor.LOCAL, new ConfiguracaoDoServidor("localhost", 8080, true));
        assertNotEquals(ConfiguracaoDoServidor.LOCAL, new ConfiguracaoDoServidor("localhost", 8081, false));
    }
}
