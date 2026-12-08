package br.unifor.missaomarte.servidor.autenticacao;

import br.unifor.missaomarte.servidor.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/auth/login. */
class AutenticacaoApiTest extends ApiTestBase {

    @Test
    void loginCorretoDevolveTokenBearerComExpiracaoENome() throws Exception {
        cadastrar("Levi", SENHA);
        postJson("/api/auth/login", credenciais("levi", SENHA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEm").isString())
                .andExpect(jsonPath("$.nome").value("Levi"))
                .andExpect(content().string(not(containsString(SENHA))));
    }

    @Test
    void senhaErradaEUsuarioInexistenteTemAMesmaResposta() throws Exception {
        cadastrar("Levi", SENHA);
        String senhaErrada = postJson("/api/auth/login", credenciais("Levi", "senha-errada-1"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String inexistente = postJson("/api/auth/login", credenciais("Ninguem", "senha-errada-1"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(senhaErrada, inexistente);
        assertTrue(senhaErrada.contains("Usuário ou senha inválidos."), senhaErrada);
    }

    @Test
    void loginSemSenhaDevolve400() throws Exception {
        postJson("/api/auth/login", "{\"nome\":\"Levi\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));
    }

    /** O conteúdo do JWT é só Base64: qualquer um lê. Por isso a senha nunca entra nele. */
    @Test
    void tokenTemOIdDoUsuarioNoSubENaoTemASenha() throws Exception {
        String id = cadastrar("Levi", SENHA).andReturn().getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");
        String token = entrar("Levi", SENHA);
        String dados = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertTrue(dados.contains("\"sub\":\"" + id + "\""), dados);
        assertTrue(dados.contains("\"exp\""), dados);
        assertFalse(dados.contains(SENHA), dados);
    }

    @Test
    void tokenValeDuasHoras() throws Exception {
        cadastrar("Levi", SENHA);
        String token = entrar("Levi", SENHA);
        String dados = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        long iat = Long.parseLong(dados.replaceAll(".*\"iat\":(\\d+).*", "$1"));
        long exp = Long.parseLong(dados.replaceAll(".*\"exp\":(\\d+).*", "$1"));
        assertEquals(2 * 60 * 60, exp - iat);
    }

    @Test
    void toStringDoLoginEDaRespostaNaoMostramSegredos() {
        assertFalse(new LoginRequisicao("Levi", SENHA).toString().contains(SENHA));
        assertFalse(new TokenResposta("abc.def.ghi", "Bearer", null, "Levi").toString().contains("abc.def.ghi"));
    }
}
