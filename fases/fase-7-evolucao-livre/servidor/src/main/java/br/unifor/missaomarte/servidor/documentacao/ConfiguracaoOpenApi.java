package br.unifor.missaomarte.servidor.documentacao;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Documentação interativa da API (springdoc-openapi).
 *
 * <ul>
 *   <li>Swagger UI: http://localhost:8080/swagger-ui.html</li>
 *   <li>Descrição OpenAPI em JSON: http://localhost:8080/v3/api-docs</li>
 * </ul>
 *
 * O esquema "bearer" faz aparecer o botão Authorize: cole nele o token do
 * POST /api/auth/login, e o Swagger UI passa a enviar o cabeçalho
 * Authorization: Bearer ... nas rotas marcadas com @SecurityRequirement.
 *
 * As páginas são só de leitura e públicas (ConfiguracaoSeguranca). Em produção,
 * desligue-as com SPRINGDOC_SWAGGERUI_ENABLED=false e SPRINGDOC_APIDOCS_ENABLED=false.
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Missão Marte Unifor - API do ranking",
        version = "6.0",
        description = "Cadastro, login, registro de partidas, histórico e ranking global do jogo. "
                + "Rotas protegidas exigem o token do login (botão Authorize)."))
@SecurityScheme(
        name = "bearer",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token do POST /api/auth/login (válido por 2 horas). Cole só o valor, sem \"Bearer\".")
public class ConfiguracaoOpenApi {
}
