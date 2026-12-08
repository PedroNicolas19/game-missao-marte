package br.unifor.missaomarte.servidor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes de API: sobe a aplicação inteira com o banco H2 em memória
 * (src/test/resources/application.properties) e chama as rotas pelo MockMvc,
 * sem abrir porta de rede.
 *
 * @Transactional desfaz tudo o que cada teste gravou: os testes não dependem da ordem.
 * No Spring Boot 4, o @SpringBootTest não configura o MockMvc sozinho; daí o @AutoConfigureMockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTestBase {

    protected static final String SENHA = "senha-forte-1";
    private static final Pattern TOKEN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");

    @Autowired
    protected MockMvc mvc;

    protected ResultActions postJson(String rota, String json) throws Exception {
        return mvc.perform(post(rota).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions postJson(String rota, String json, String token) throws Exception {
        return mvc.perform(comToken(post(rota), token).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions getComToken(String rota, String token) throws Exception {
        return mvc.perform(comToken(get(rota), token));
    }

    protected static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token);
    }

    protected static String credenciais(String nome, String senha) {
        return "{\"nome\":\"" + nome + "\",\"senha\":\"" + senha + "\"}";
    }

    protected ResultActions cadastrar(String nome, String senha) throws Exception {
        return postJson("/api/usuarios", credenciais(nome, senha));
    }

    /** Cadastra (se preciso) e entra, devolvendo o token. */
    protected String cadastrarEEntrar(String nome) throws Exception {
        cadastrar(nome, SENHA).andExpect(status().isCreated());
        return entrar(nome, SENHA);
    }

    protected String entrar(String nome, String senha) throws Exception {
        String corpo = postJson("/api/auth/login", credenciais(nome, senha))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Matcher m = TOKEN.matcher(corpo);
        if (!m.find()) {
            throw new AssertionError("Resposta do login sem token");
        }
        return m.group(1);
    }

    protected static String partida(String dificuldade, String resultado, int pontuacao, int duracao, int movimentos) {
        return "{\"dificuldade\":\"" + dificuldade + "\",\"resultado\":\"" + resultado + "\",\"pontuacao\":"
                + pontuacao + ",\"duracaoSegundos\":" + duracao + ",\"movimentos\":" + movimentos + "}";
    }

    protected ResultActions registrar(String token, String json) throws Exception {
        return postJson("/api/partidas", json, token);
    }
}
