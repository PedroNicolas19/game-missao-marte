package br.unifor.missaomarte.servidor.documentacao;

import br.unifor.missaomarte.servidor.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Com a documentação desligada (como num servidor publicado: SPRINGDOC_SWAGGERUI_ENABLED=false
 * e SPRINGDOC_APIDOCS_ENABLED=false), as páginas deixam de existir, e o resto da API não muda.
 */
@TestPropertySource(properties = {"springdoc.swagger-ui.enabled=false", "springdoc.api-docs.enabled=false"})
class SwaggerDesligadoApiTest extends ApiTestBase {

    @Test
    void paginasDaDocumentacaoSomem() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
    }

    @Test
    void aApiContinuaFuncionando() throws Exception {
        String token = cadastrarEEntrar("piloto_sem_docs");
        getComToken("/api/ranking", token).andExpect(status().isOk());
        mvc.perform(get("/api/ranking")).andExpect(status().isUnauthorized());
    }
}
