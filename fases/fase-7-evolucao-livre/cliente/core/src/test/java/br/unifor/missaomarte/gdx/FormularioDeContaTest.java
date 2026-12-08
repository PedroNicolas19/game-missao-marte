package br.unifor.missaomarte.gdx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Formulário de entrar e criar conta: sem libGDX, testado sem janela. */
class FormularioDeContaTest {

    private static FormularioDeConta comNomeESenha(String nome, String senha) {
        FormularioDeConta f = new FormularioDeConta();
        nome.chars().forEach(c -> f.digitar((char) c));
        f.trocarCampo();
        senha.chars().forEach(c -> f.digitar((char) c));
        return f;
    }

    @Test
    void nomeAceitaLetrasNumerosSublinhadoEHifen() {
        FormularioDeConta f = new FormularioDeConta();
        for (char c : "Levi_7-b".toCharArray()) {
            assertTrue(f.digitar(c), "deveria aceitar " + c);
        }
        assertEquals("Levi_7-b", f.getNome());
    }

    @Test
    void nomeRejeitaEspacoAcentoESimbolos() {
        FormularioDeConta f = new FormularioDeConta();
        for (char c : " ãé@.\"/".toCharArray()) {
            assertFalse(f.digitar(c), "deveria rejeitar " + c);
        }
        assertEquals("", f.getNome());
    }

    @Test
    void nomeParaEm20Caracteres() {
        FormularioDeConta f = new FormularioDeConta();
        for (int i = 0; i < 25; i++) {
            f.digitar('a');
        }
        assertEquals(20, f.getNome().length());
    }

    @Test
    void senhaAceitaQualquerCaractereVisivelEMascara() {
        FormularioDeConta f = comNomeESenha("Levi", "a\"b\\c ç!");
        assertEquals("a\"b\\c ç!", f.getSenha());
        assertEquals("********", f.senhaMascarada());
    }

    @Test
    void senhaRejeitaCaractereDeControle() {
        FormularioDeConta f = new FormularioDeConta();
        f.trocarCampo();
        assertFalse(f.digitar('\t'));
        assertFalse(f.digitar('\n'));
        assertEquals("", f.getSenha());
    }

    /** O limite é de 72 bytes (BCrypt): com "é" (2 bytes) cabem só 36. */
    @Test
    void senhaParaEm72Bytes() {
        FormularioDeConta ascii = comNomeESenha("Levi", "a".repeat(80));
        assertEquals(72, ascii.getSenha().length());
        FormularioDeConta acentos = comNomeESenha("Levi", "é".repeat(50));
        assertEquals(36, acentos.getSenha().length());
    }

    @Test
    void apagarAgeNoCampoAtivo() {
        FormularioDeConta f = comNomeESenha("Levi", "1234");
        f.apagar();
        assertEquals("123", f.getSenha());
        assertEquals("Levi", f.getNome());
        f.trocarCampo();
        f.apagar();
        assertEquals("Lev", f.getNome());
        f.apagar();
        f.apagar();
        f.apagar();
        f.apagar(); // campo já vazio: nada acontece
        assertEquals("", f.getNome());
    }

    @Test
    void trocaDeCampoEDeModo() {
        FormularioDeConta f = new FormularioDeConta();
        assertEquals(FormularioDeConta.Campo.NOME, f.getCampoAtivo());
        assertEquals(FormularioDeConta.Modo.ENTRAR, f.getModo());
        f.trocarCampo();
        assertEquals(FormularioDeConta.Campo.SENHA, f.getCampoAtivo());
        f.trocarCampo();
        assertEquals(FormularioDeConta.Campo.NOME, f.getCampoAtivo());
        f.trocarModo();
        assertEquals(FormularioDeConta.Modo.CRIAR, f.getModo());
        f.trocarModo();
        assertEquals(FormularioDeConta.Modo.ENTRAR, f.getModo());
    }

    @Test
    void entrarSoExigeNomeESenhaPreenchidos() {
        assertEquals("Digite o nome do piloto.", comNomeESenha("", "x").validar());
        assertEquals("Digite a senha.", comNomeESenha("ab", "").validar());
        assertNull(comNomeESenha("ab", "x").validar(), "no login, regras do cadastro não se aplicam");
    }

    @Test
    void criarContaValidaComoOServidor() {
        FormularioDeConta curto = comNomeESenha("ab", "senha-forte-1");
        curto.trocarModo();
        assertEquals("O nome deve ter de 3 a 20 caracteres: letras, números, _ ou -.", curto.validar());

        FormularioDeConta senhaCurta = comNomeESenha("Levi", "1234567");
        senhaCurta.trocarModo();
        assertEquals("A senha deve ter pelo menos 8 caracteres.", senhaCurta.validar());

        FormularioDeConta certo = comNomeESenha("Levi", "12345678");
        certo.trocarModo();
        assertNull(certo.validar());
    }

    @Test
    void definirTextoAplicaAsMesmasRegrasDaDigitacao() {
        FormularioDeConta f = new FormularioDeConta();
        // Espaço, @ e acentos não entram pelo teclado; também não entram pela caixa nativa.
        assertEquals(6, f.definirTexto(FormularioDeConta.Campo.NOME, "Lev i@ãé_7"));
        assertEquals("Levi_7", f.getNome());
        // 20 é o máximo: o excesso é descartado.
        f.definirTexto(FormularioDeConta.Campo.NOME, "abcdefghijklmnopqrstuvwxyz");
        assertEquals("abcdefghijklmnopqrst", f.getNome());
    }

    @Test
    void definirTextoDaSenhaSubstituiEDescartaControle() {
        FormularioDeConta f = new FormularioDeConta();
        f.definirTexto(FormularioDeConta.Campo.SENHA, "primeira");
        f.definirTexto(FormularioDeConta.Campo.SENHA, "nova\nsenha");
        assertEquals("novasenha", f.getSenha());
        assertEquals("*********", f.senhaMascarada());
    }

    @Test
    void definirTextoNaoMudaOCampoAtivo() {
        FormularioDeConta f = new FormularioDeConta();
        f.definirTexto(FormularioDeConta.Campo.SENHA, "12345678");
        assertEquals(FormularioDeConta.Campo.NOME, f.getCampoAtivo());
    }

    @Test
    void selecionarEscolheOCampoTocado() {
        FormularioDeConta f = new FormularioDeConta();
        f.selecionar(FormularioDeConta.Campo.SENHA);
        assertEquals(FormularioDeConta.Campo.SENHA, f.getCampoAtivo());
        f.digitar('x');
        assertEquals("x", f.getSenha());
        f.selecionar(FormularioDeConta.Campo.NOME);
        assertEquals(FormularioDeConta.Campo.NOME, f.getCampoAtivo());
    }
}
