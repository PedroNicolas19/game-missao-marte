package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.Resposta;
import br.unifor.missaomarte.aplicacao.servidor.Sessao;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Entrar ou criar conta. Tab ou setas trocam de campo, F2 alterna entre entrar
 * e criar conta, Enter confirma, Esc volta. A senha aparece só como asteriscos.
 *
 * Ao criar a conta, o jogo entra sozinho em seguida (cadastro e depois login).
 * Enquanto espera o servidor, as teclas são ignoradas. Aqui o M é letra: o
 * atalho do som fica desligado.
 */
class TelaConta extends TelaBase {

    private final FormularioDeConta formulario = new FormularioDeConta();
    private boolean enviando;
    private String mensagem = "";
    private Color corMensagem = Color.YELLOW;

    TelaConta(MissaoMarteJogo jogo) {
        super(jogo);
    }

    @Override
    protected boolean aceitaAtalhoDoSom() {
        return false;
    }

    @Override
    public boolean keyDown(int tecla) {
        if (enviando) {
            return true;
        }
        switch (tecla) {
            case Keys.TAB:
            case Keys.UP:
            case Keys.DOWN:
                formulario.trocarCampo();
                return true;
            case Keys.F2:
                jogo.getTocador().tocar(Som.SELECIONAR);
                formulario.trocarModo();
                mensagem = "";
                return true;
            case Keys.BACKSPACE:
                formulario.apagar();
                return true;
            case Keys.ENTER:
            case Keys.NUMPAD_ENTER:
                jogo.getTocador().tocar(Som.SELECIONAR);
                confirmar();
                return true;
            case Keys.ESCAPE:
                jogo.trocarTela(new TelaMenu(jogo));
                return true;
            default:
                return false;
        }
    }

    @Override
    public boolean keyTyped(char caractere) {
        if (enviando || Character.isISOControl(caractere)) {
            return false;
        }
        return formulario.digitar(caractere);
    }

    private void confirmar() {
        String problema = formulario.validar();
        if (problema != null) {
            mostrar(problema, Color.ORANGE);
            return;
        }
        enviando = true;
        String nome = formulario.getNome();
        String senha = formulario.getSenha();
        if (formulario.getModo() == FormularioDeConta.Modo.CRIAR) {
            mostrar("Criando a conta...", Color.LIGHT_GRAY);
            jogo.getServidor().cadastrar(nome, senha, resposta -> {
                if (resposta.isSucesso()) {
                    mostrar("Conta criada. Entrando...", Color.LIGHT_GRAY);
                    entrar(resposta.getValor(), senha);
                } else {
                    falhou(resposta.getMensagem());
                }
            });
        } else {
            mostrar("Entrando...", Color.LIGHT_GRAY);
            entrar(nome, senha);
        }
    }

    private void entrar(String nome, String senha) {
        jogo.getServidor().entrar(nome, senha, this::aoEntrar);
    }

    /** Chamado na thread de desenho (o adaptador usa postRunnable). */
    private void aoEntrar(Resposta<Sessao> resposta) {
        if (!resposta.isSucesso()) {
            falhou(resposta.getMensagem());
            return;
        }
        jogo.entrarNaConta(resposta.getValor());
        if (isVisivel()) {
            jogo.trocarTela(new TelaMenu(jogo));
        }
    }

    private void falhou(String motivo) {
        enviando = false;
        mostrar(motivo, Color.RED);
    }

    private void mostrar(String texto, Color cor) {
        mensagem = texto;
        corMensagem = cor;
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        painel(formas, 150, 130, 500, 330);
        float y = formulario.getCampoAtivo() == FormularioDeConta.Campo.NOME ? 368 : 318;
        formas.setColor(1f, 0.55f, 0.1f, 0.35f);
        formas.rect(330, y, 270, 30);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        float centro = MissaoMarteJogo.LARGURA / 2f;
        boolean criar = formulario.getModo() == FormularioDeConta.Modo.CRIAR;
        escreverTitulo(batch, fonte, criar ? "CRIAR CONTA" : "ENTRAR NA CONTA", 510);
        escreverCentralizado(batch, fonte, criar
                        ? "Escolha um nome e uma senha para o ranking global."
                        : "Entre para enviar suas partidas ao ranking global.",
                centro, 430, Color.LIGHT_GRAY);

        boolean noNome = formulario.getCampoAtivo() == FormularioDeConta.Campo.NOME;
        escrever(batch, fonte, "Nome:", 190, 390, Color.LIGHT_GRAY);
        escrever(batch, fonte, formulario.getNome() + (noNome ? "_" : ""), 340, 390, Color.WHITE);
        escrever(batch, fonte, "Senha:", 190, 340, Color.LIGHT_GRAY);
        escrever(batch, fonte, formulario.senhaMascarada() + (noNome ? "" : "_"), 340, 340, Color.WHITE);

        if (criar) {
            escreverCentralizado(batch, fonte, "Nome: 3 a 20 letras, números, _ ou -   |   Senha: 8 ou mais caracteres",
                    centro, 285, Color.GRAY);
        }
        escreverCentralizado(batch, fonte, mensagem, centro, 250, corMensagem);

        escreverCentralizado(batch, fonte, "Tab ou setas: trocar de campo   |   F2: "
                + (criar ? "já tenho conta (entrar)" : "criar uma conta nova"), centro, 190, Color.LIGHT_GRAY);
        escreverCentralizado(batch, fonte, "Enter: confirmar   |   Esc: voltar ao menu", centro, 160, Color.LIGHT_GRAY);
    }
}
