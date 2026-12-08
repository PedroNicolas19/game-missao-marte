package br.unifor.missaomarte.servidor.seguranca;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;

/**
 * Regras de acesso, hash de senha e tokens.
 *
 * <ul>
 *   <li>Tudo é protegido por padrão; só cadastro, login, a verificação de saúde, a página de
 *       erro e a LEITURA da documentação (Swagger UI e descrição OpenAPI) são públicos.
 *       Uma rota nova nasce exigindo token, e não aberta por esquecimento.</li>
 *   <li>Sem estado: nenhuma sessão nem cookie. Cada requisição traz o token no
 *       cabeçalho Authorization. Como o navegador não envia esse cabeçalho sozinho
 *       (ele envia cookies), não há o ataque CSRF, e a proteção pode ficar desligada.</li>
 *   <li>Tokens HS256: a mesma chave secreta assina (encoder) e confere (decoder).</li>
 * </ul>
 */
@Configuration
public class ConfiguracaoSeguranca {

    @Bean
    SecurityFilterChain regrasDeAcesso(HttpSecurity http) throws Exception {
        EntradaNaoAutorizada naoAutorizado = new EntradaNaoAutorizada();
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rotas -> rotas
                        .requestMatchers(HttpMethod.POST, "/api/usuarios", "/api/auth/login").permitAll()
                        // Fase 6: verificação de saúde, pública (o jogo testa a conexão antes de entrar).
                        .requestMatchers(HttpMethod.GET, "/api/saude").permitAll()
                        // Sem isso, um erro dentro de uma rota pública (400, 409) viraria 401.
                        .requestMatchers("/error").permitAll()
                        // Documentação interativa: só leitura (GET). As rotas da API continuam
                        // exigindo token, inclusive quando chamadas pelo botão "Try it out".
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(recurso -> recurso
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(naoAutorizado))
                .exceptionHandling(erros -> erros.authenticationEntryPoint(naoAutorizado))
                .httpBasic(basico -> basico.disable())
                .formLogin(formulario -> formulario.disable());
        return http.build();
    }

    @Bean
    PasswordEncoder codificadorDeSenha(PropriedadesDeSeguranca propriedades) {
        return new BCryptPasswordEncoder(propriedades.bcryptCusto());
    }

    @Bean
    SecretKey chaveDoToken(PropriedadesDeSeguranca propriedades) {
        return ChaveDoToken.criar(propriedades.tokenSegredo());
    }

    @Bean
    JwtEncoder codificadorDeToken(SecretKey chave) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave));
    }

    /** Confere a assinatura, a expiração e o emissor de cada token recebido. */
    @Bean
    JwtDecoder decodificadorDeToken(SecretKey chave) {
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(chave)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decodificador.setJwtValidator(JwtValidators.createDefaultWithIssuer(ServicoDeToken.EMISSOR));
        return decodificador;
    }
}
