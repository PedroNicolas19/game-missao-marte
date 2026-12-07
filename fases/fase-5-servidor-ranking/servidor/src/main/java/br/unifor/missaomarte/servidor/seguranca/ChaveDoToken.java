package br.unifor.missaomarte.servidor.seguranca;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/**
 * Monta a chave HMAC (HS256) que assina e confere os tokens.
 *
 * Com a variável de ambiente, todos os tokens continuam válidos depois de
 * reiniciar o servidor. Sem ela, um segredo aleatório é gerado a cada
 * execução: funciona, mas reiniciar o servidor desconecta todo mundo, e o log avisa.
 */
final class ChaveDoToken {

    static final int MINIMO_BYTES = 32;
    private static final Logger LOG = LoggerFactory.getLogger(ChaveDoToken.class);

    private ChaveDoToken() {
    }

    static SecretKey criar(String segredo) {
        byte[] bytes;
        if (segredo == null || segredo.isBlank()) {
            bytes = new byte[MINIMO_BYTES];
            new SecureRandom().nextBytes(bytes);
            LOG.warn("MISSAOMARTE_TOKEN_SEGREDO não foi definida: usando um segredo aleatório. "
                    + "Os tokens deixam de valer quando o servidor reinicia.");
        } else {
            bytes = segredo.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < MINIMO_BYTES) {
                // A mensagem diz o tamanho, nunca o valor.
                throw new IllegalStateException("MISSAOMARTE_TOKEN_SEGREDO precisa ter pelo menos "
                        + MINIMO_BYTES + " bytes (tem " + bytes.length + ").");
            }
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
