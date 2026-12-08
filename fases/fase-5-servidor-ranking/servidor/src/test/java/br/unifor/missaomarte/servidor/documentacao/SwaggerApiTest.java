package br.unifor.missaomarte.servidor.documentacao;

import br.unifor.missaomarte.servidor.ApiTestBase;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Swagger UI e descrição OpenAPI: públicos, só de leitura, e a API continua protegida. */
class SwaggerApiTest extends ApiTestBase {

    @Test
    void descricaoOpenApiListaAsRotasSemToken() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Missão Marte Unifor - API do ranking"))
                .andExpect(jsonPath("$.paths['/api/usuarios'].post").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/partidas'].post").exists())
                .andExpect(jsonPath("$.paths['/api/partidas/minhas'].get").exists())
                .andExpect(jsonPath("$.paths['/api/ranking'].get").exists());
    }

    @Test
    void declaraOEsquemaBearerSoNasRotasProtegidas() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearer.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearer.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.paths['/api/ranking'].get.security[0].bearer").exists())
                .andExpect(jsonPath("$.paths['/api/partidas'].post.security[0].bearer").exists())
                .andExpect(jsonPath("$.paths['/api/partidas/minhas'].get.security[0].bearer").exists())
                .andExpect(jsonPath("$.paths['/api/usuarios'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").doesNotExist());
    }

    @Test
    void oTokenDoLoginNaoApareceComoParametro() throws Exception {
        // O usuário vem do token (@AuthenticationPrincipal), e não de um parâmetro que o cliente escolhe.
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/partidas/minhas'].get.parameters[*].name",
                        containsInAnyOrder("pagina", "tamanho")));
    }

    @Test
    void paginaDoSwaggerAbreSemToken() throws Exception {
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("swagger-ui")));
    }

    @Test
    void soALeituraEPublica() throws Exception {
        mvc.perform(post("/v3/api-docs")).andExpect(status().isUnauthorized());
        mvc.perform(put("/v3/api-docs")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/swagger-ui/index.html")).andExpect(status().isUnauthorized());
    }

    @Test
    void aApiContinuaExigindoToken() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/api/ranking")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/partidas/minhas")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/partidas")).andExpect(status().isUnauthorized());
    }
}
