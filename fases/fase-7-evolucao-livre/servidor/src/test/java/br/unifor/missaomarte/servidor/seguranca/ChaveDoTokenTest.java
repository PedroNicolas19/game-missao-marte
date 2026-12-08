package br.unifor.missaomarte.servidor.seguranca;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Segredo do token: tamanho mínimo e geração aleatória quando a variável falta. */
class ChaveDoTokenTest {

    @Test
    void segredoCurtoDemaisImpedeOServidorDeSubirSemMostrarOValor() {
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> ChaveDoToken.criar("curto-demais"));
        assertFalse(erro.getMessage().contains("curto-demais"), erro.getMessage());
    }

    @Test
    void semSegredoGeraChavesAleatoriasDe32Bytes() {
        SecretKey a = ChaveDoToken.criar("");
        SecretKey b = ChaveDoToken.criar(null);
        assertEquals(32, a.getEncoded().length);
        assertFalse(java.util.Arrays.equals(a.getEncoded(), b.getEncoded()));
    }

    @Test
    void segredoDaVariavelViraAChaveHmac() {
        String segredo = "x".repeat(32);
        SecretKey chave = ChaveDoToken.criar(segredo);
        assertEquals("HmacSHA256", chave.getAlgorithm());
        assertArrayEquals(segredo.getBytes(), chave.getEncoded());
    }
}
