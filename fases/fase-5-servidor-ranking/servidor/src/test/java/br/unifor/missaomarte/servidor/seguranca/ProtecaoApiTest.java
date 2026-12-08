package br.unifor.missaomarte.servidor.seguranca;

import br.unifor.missaomarte.servidor.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Rotas protegidas: sem token, token inválido, expirado, de outra chave e válido. */
class ProtecaoApiTest extends ApiTestBase {

    @Autowired
    private JwtEncoder codificador;

    @Test
    void semTokenDevolve401EmProblemDetail() throws Exception {
        mvc.perform(get("/api/ranking"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/partidas/minhas")).andExpect(status().isUnauthorized());
        postJson("/api/partidas", partida("MEDIO", "VITORIA", 10, 10, 10)).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenMalformadoDevolve401() throws Exception {
        getComToken("/api/ranking", "nao-e-um-jwt").andExpect(status().isUnauthorized());
    }

    /** A validação aceita 60 s de diferença de relógio; o token venceu há 1 hora. */
    @Test
    void tokenExpiradoDevolve401() throws Exception {
        Instant emitido = Instant.now().minus(3, ChronoUnit.HOURS);
        getComToken("/api/ranking", token(codificador, emitido, emitido.plus(2, ChronoUnit.HOURS)))
                .andExpect(status().isUnauthorized());
    }

    /** Token com formato certo, mas assinado com outra chave (falsificado). */
    @Test
    void tokenAssinadoComOutraChaveDevolve401() throws Exception {
        byte[] outra = "uma-chave-que-o-servidor-nao-conhece-123".getBytes(StandardCharsets.UTF_8);
        JwtEncoder falsificador = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(outra, "HmacSHA256")));
        Instant agora = Instant.now();
        getComToken("/api/ranking", token(falsificador, agora, agora.plus(1, ChronoUnit.HOURS)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenValidoDevolve200() throws Exception {
        getComToken("/api/ranking", cadastrarEEntrar("Levi")).andExpect(status().isOk());
    }

    @Test
    void rotaNaoListadaTambemExigeToken() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/qualquer-coisa")).andExpect(status().isUnauthorized());
    }

    private static String token(JwtEncoder encoder, Instant emitido, Instant expira) {
        JwtClaimsSet dados = JwtClaimsSet.builder()
                .issuer(ServicoDeToken.EMISSOR)
                .subject("1")
                .issuedAt(emitido)
                .expiresAt(expira)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), dados))
                .getTokenValue();
    }
}
