package br.unifor.missaomarte.servidor.seguranca;

import br.unifor.missaomarte.servidor.usuario.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/**
 * Emite os tokens JWT. Dentro do token vão só o id do usuário ("sub"), o nome,
 * a emissão e a expiração. Nunca a senha: o conteúdo de um JWT é apenas
 * codificado em Base64, e qualquer um que tenha o token consegue lê-lo.
 */
@Service
public class ServicoDeToken {

    public static final String EMISSOR = "missao-marte-servidor";

    private final JwtEncoder codificador;
    private final PropriedadesDeSeguranca propriedades;
    private final Clock relogio;

    public ServicoDeToken(JwtEncoder codificador, PropriedadesDeSeguranca propriedades, Clock relogio) {
        this.codificador = codificador;
        this.propriedades = propriedades;
        this.relogio = relogio;
    }

    public TokenEmitido emitir(Usuario usuario) {
        Instant agora = relogio.instant();
        Instant expiraEm = agora.plus(propriedades.tokenValidade());
        JwtClaimsSet dados = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .subject(String.valueOf(usuario.getId()))
                .claim("nome", usuario.getNome())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        Jwt jwt = codificador.encode(JwtEncoderParameters.from(cabecalho, dados));
        return new TokenEmitido(jwt.getTokenValue(), expiraEm);
    }

    /** Token assinado e quando ele expira. */
    public record TokenEmitido(String valor, Instant expiraEm) {

        @Override
        public String toString() {
            return "TokenEmitido[expiraEm=" + expiraEm + "]";
        }
    }
}
