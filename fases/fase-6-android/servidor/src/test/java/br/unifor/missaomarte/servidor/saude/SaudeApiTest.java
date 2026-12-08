package br.unifor.missaomarte.servidor.saude;

import br.unifor.missaomarte.servidor.ApiTestBase;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /api/saude é pública; o resto da API continua protegida (Fase 6). */
class SaudeApiTest extends ApiTestBase {

    @Test
    void saudeRespondeOkSemToken() throws Exception {
        mvc.perform(get("/api/saude"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void saudeComTokenTambemResponde() throws Exception {
        String token = cadastrarEEntrar("saude_com_token");
        getComToken("/api/saude", token).andExpect(status().isOk());
    }

    @Test
    void soOGetEPublico() throws Exception {
        mvc.perform(post("/api/saude")).andExpect(status().isUnauthorized());
    }

    @Test
    void apareceNoSwaggerComoRotaPublica() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/saude'].get").exists())
                .andExpect(jsonPath("$.paths['/api/saude'].get.security").doesNotExist());
    }

    @Test
    void restoDaApiContinuaProtegido() throws Exception {
        mvc.perform(get("/api/ranking")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/partidas/minhas")).andExpect(status().isUnauthorized());
    }
}
