package br.unifor.missaomarte.servidor.usuario;

import br.unifor.missaomarte.servidor.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/usuarios: cadastro, hash da senha, nome único e validação. */
class UsuarioApiTest extends ApiTestBase {

    @Autowired
    private RepositorioUsuarios usuarios;

    @Test
    void cadastroDevolve201ComIdENomeESemSenha() throws Exception {
        cadastrar("Levi", SENHA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Levi"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.hashSenha").doesNotExist())
                .andExpect(content().string(not(containsString(SENHA))));
    }

    @Test
    void bancoGuardaHashBCryptDiferenteDaSenha() throws Exception {
        cadastrar("Levi", SENHA);
        String hash = usuarios.findByNomeNormalizado("levi").orElseThrow().getHashSenha();
        assertNotEquals(SENHA, hash);
        assertTrue(hash.startsWith("$2a$10$"), "hash BCrypt com custo 10 nos testes: " + hash.substring(0, 7));
    }

    @Test
    void mesmaSenhaGeraHashesDiferentesPorCausaDoSal() throws Exception {
        cadastrar("Levi", SENHA);
        cadastrar("Pedro", SENHA);
        String hashLevi = usuarios.findByNomeNormalizado("levi").orElseThrow().getHashSenha();
        String hashPedro = usuarios.findByNomeNormalizado("pedro").orElseThrow().getHashSenha();
        assertNotEquals(hashLevi, hashPedro);
    }

    @Test
    void nomeRepetidoComOutraCaixaDevolve409() throws Exception {
        cadastrar("Levi", SENHA).andExpect(status().isCreated());
        cadastrar("LEVI", "outra-senha-9")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Esse nome já está em uso."));
    }

    /** A regra do nome único está no banco, e não só no código: o índice barra a segunda gravação. */
    @Test
    void indiceUnicoDoBancoBarraNomeNormalizadoRepetido() {
        usuarios.saveAndFlush(new Usuario("Leo", "hash-1", Instant.now()));
        assertThrows(DataIntegrityViolationException.class,
                () -> usuarios.saveAndFlush(new Usuario("LEO", "hash-2", Instant.now())));
    }

    @Test
    void nomeInvalidoDevolve400ComOCampo() throws Exception {
        for (String nome : new String[]{"ab", "nome com espaco", "abcdefghijklmnopqrstu", "jo@o", "Joã"}) {
            cadastrar(nome, SENHA)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[*].campo", hasItem("nome")));
        }
    }

    @Test
    void nomeComLetrasNumerosSublinhadoEHifenEAceito() throws Exception {
        cadastrar("Piloto_7-b", SENHA).andExpect(status().isCreated());
    }

    @Test
    void senhaCurtaDevolve400() throws Exception {
        cadastrar("Levi", "1234567")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A senha deve ter pelo menos 8 caracteres."));
    }

    @Test
    void senhaDe72BytesEAceitaEDe73NaoPorCausaDoLimiteDoBCrypt() throws Exception {
        cadastrar("Levi", "a".repeat(72)).andExpect(status().isCreated());
        cadastrar("Pedro", "a".repeat(73))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].mensagem").value("A senha deve ter no máximo 72 bytes."));
    }

    /** "é" ocupa 2 bytes: 40 caracteres acentuados são 80 bytes, acima do limite. */
    @Test
    void limiteDaSenhaEContadoEmBytesENaoEmCaracteres() throws Exception {
        cadastrar("Levi", "é".repeat(40)).andExpect(status().isBadRequest());
        cadastrar("Pedro", "é".repeat(36)).andExpect(status().isCreated());
    }

    @Test
    void camposAusentesDevolvem400() throws Exception {
        postJson("/api/usuarios", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[*].campo", hasItem("nome")))
                .andExpect(jsonPath("$.erros[*].campo", hasItem("senha")));
    }

    @Test
    void toStringDoCadastroNaoMostraASenha() {
        String texto = new CadastroRequisicao("Levi", SENHA).toString();
        assertTrue(texto.contains("Levi") && !texto.contains(SENHA), texto);
    }
}
