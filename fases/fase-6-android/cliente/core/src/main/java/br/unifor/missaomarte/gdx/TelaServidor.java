package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.Carregamento;
import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoDoServidor;
import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoInvalidaException;
import br.unifor.missaomarte.gdx.toque.AreaDeToque;
import br.unifor.missaomarte.gdx.toque.Retangulo;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuração do servidor de ranking (Fase 6): endereço, porta e HTTPS.
 *
 * <ul>
 *   <li>F5 (Testar) chama GET /api/saude no endereço DIGITADO, antes de salvar;</li>
 *   <li>Enter (Salvar) grava endereço, porta e HTTPS e passa a usá-los na hora;
 *       se o servidor mudou, a sessão é encerrada (o token é de outro servidor);</li>
 *   <li>F6 (Padrão) apaga o valor salvo e volta ao padrão do lançador;</li>
 *   <li>Esc volta para a tela de onde veio (menu ou conta).</li>
 * </ul>
 * Endereço inválido mostra a mensagem da validação e nada é salvo. Com HTTP fora
 * da rede local aparece um aviso: senha e token iriam sem criptografia.
 *
 * Aqui o M é letra (de um nome de máquina): o atalho do som fica desligado.
 */
class TelaServidor extends TelaBase {

    private static final Retangulo LINHA_ENDERECO = new Retangulo(290, 374, 370, 30);
    private static final Retangulo LINHA_PORTA = new Retangulo(290, 329, 370, 30);
    private static final Retangulo LINHA_HTTPS = new Retangulo(290, 284, 370, 30);

    private final FormularioDeServidor formulario = new FormularioDeServidor();
    /** Para onde o Esc volta: true = tela de conta. */
    private final boolean veioDaConta;
    /** Teste de conexão em andamento ou concluído; null se não houve teste desde a última edição. */
    private Carregamento<String> teste;
    private ConfiguracaoDoServidor testado;
    private String mensagem = "";
    private Color corMensagem = Color.YELLOW;

    TelaServidor(MissaoMarteJogo jogo, boolean veioDaConta) {
        super(jogo);
        this.veioDaConta = veioDaConta;
        formulario.preencherCom(jogo.getServidorEmUso());
    }

    @Override
    protected boolean aceitaAtalhoDoSom() {
        return false;
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean keyDown(int tecla) {
        switch (tecla) {
            case Keys.TAB:
            case Keys.DOWN:
                formulario.proximoCampo();
                return true;
            case Keys.UP:
                formulario.campoAnterior();
                return true;
            case Keys.SPACE:
            case Keys.LEFT:
            case Keys.RIGHT:
                if (formulario.getCampoAtivo() == FormularioDeServidor.Campo.HTTPS) {
                    alternarHttps();
                    return true;
                }
                return false;
            case Keys.BACKSPACE:
                formulario.apagar();
                editado();
                return true;
            case Keys.F5:
                jogo.getTocador().tocar(Som.SELECIONAR);
                testar();
                return true;
            case Keys.ENTER:
            case Keys.NUMPAD_ENTER:
                jogo.getTocador().tocar(Som.SELECIONAR);
                salvar();
                return true;
            case Keys.F6:
                jogo.getTocador().tocar(Som.SELECIONAR);
                restaurar();
                return true;
            case Keys.ESCAPE:
                jogo.trocarTela(veioDaConta ? new TelaConta(jogo) : new TelaMenu(jogo));
                return true;
            default:
                return false;
        }
    }

    @Override
    public boolean keyTyped(char caractere) {
        if (Character.isISOControl(caractere)) {
            return false;
        }
        boolean entrou = formulario.digitar(caractere);
        if (entrou) {
            editado();
        }
        return entrou;
    }

    /** Toque num campo: seleciona; no Android, abre a caixa de texto nativa. HTTPS alterna. */
    @Override
    protected boolean aoTocar(float x, float y, int ponteiro) {
        if (LINHA_ENDERECO.contem(x, y)) {
            formulario.selecionar(FormularioDeServidor.Campo.ENDERECO);
            pedirTexto("Endereço do servidor", formulario.getEndereco(), "ex.: 192.168.0.10", false,
                    Input.OnscreenKeyboardType.URI, texto -> {
                        formulario.definirTexto(FormularioDeServidor.Campo.ENDERECO, texto.trim());
                        editado();
                    });
            return true;
        }
        if (LINHA_PORTA.contem(x, y)) {
            formulario.selecionar(FormularioDeServidor.Campo.PORTA);
            pedirTexto("Porta", formulario.getPorta(), "1 a 65535", false,
                    Input.OnscreenKeyboardType.NumberPad, texto -> {
                        formulario.definirTexto(FormularioDeServidor.Campo.PORTA, texto.trim());
                        editado();
                    });
            return true;
        }
        if (LINHA_HTTPS.contem(x, y)) {
            formulario.selecionar(FormularioDeServidor.Campo.HTTPS);
            alternarHttps();
            return true;
        }
        return false;
    }

    @Override
    protected List<AreaDeToque> areasDeToque() {
        List<AreaDeToque> areas = new ArrayList<>();
        areas.add(botaoDoRodape(0, Keys.ESCAPE, "Voltar"));
        areas.add(botaoDoRodape(1, Keys.F6, "Restaurar padrão"));
        areas.add(botaoDoRodape(2, Keys.ENTER, "Salvar"));
        areas.add(botaoDoRodape(3, Keys.F5, "Testar conexão"));
        return areas;
    }

    // ------------------------------------------------------------------ ações

    private void alternarHttps() {
        formulario.alternarHttps();
        editado();
    }

    /** Qualquer mudança invalida o resultado do teste anterior. */
    private void editado() {
        teste = null;
        testado = null;
        mostrar("", Color.YELLOW);
    }

    private void testar() {
        ConfiguracaoDoServidor alvo = montar();
        if (alvo == null) {
            return;
        }
        Carregamento<String> esteTeste = new Carregamento<>();
        teste = esteTeste;
        testado = alvo;
        mostrar("", Color.YELLOW);
        log("testando conexão com " + alvo);
        jogo.getServidor().verificarSaude(alvo, resposta -> {
            esteTeste.receber(resposta);
            log("teste de conexão: " + esteTeste.getEstado());
        });
    }

    private void salvar() {
        ConfiguracaoDoServidor nova = montar();
        if (nova == null) {
            return; // inválido: nada é salvo
        }
        boolean sessaoEncerrada = jogo.trocarServidor(nova);
        mostrar(sessaoEncerrada
                ? "Salvo. Sua sessão foi encerrada: entre de novo neste servidor."
                : "Salvo. Servidor em uso: " + nova, Color.GREEN);
    }

    private void restaurar() {
        boolean sessaoEncerrada = jogo.restaurarServidorPadrao();
        formulario.preencherCom(jogo.getServidorEmUso());
        teste = null;
        testado = null;
        mostrar(sessaoEncerrada
                ? "Padrão restaurado. Sua sessão foi encerrada."
                : "Padrão restaurado: " + jogo.getServidorEmUso(), Color.GREEN);
    }

    /** @return a configuração digitada, ou null (com a mensagem na tela) se for inválida */
    private ConfiguracaoDoServidor montar() {
        try {
            return formulario.montar();
        } catch (ConfiguracaoInvalidaException e) {
            teste = null;
            mostrar(e.getMessage(), Color.ORANGE);
            return null;
        }
    }

    private void mostrar(String texto, Color cor) {
        mensagem = texto;
        corMensagem = cor;
    }

    // ------------------------------------------------------------------ desenho

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        painel(formas, 100, 90, 600, 390);
        Retangulo ativa;
        switch (formulario.getCampoAtivo()) {
            case ENDERECO: ativa = LINHA_ENDERECO; break;
            case PORTA: ativa = LINHA_PORTA; break;
            default: ativa = LINHA_HTTPS; break;
        }
        formas.setColor(1f, 0.55f, 0.1f, 0.35f);
        formas.rect(ativa.x(), ativa.y(), ativa.largura(), ativa.altura());
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        float centro = MissaoMarteJogo.LARGURA / 2f;
        escreverTitulo(batch, fonte, "SERVIDOR DE RANKING", 530);
        escreverCentralizado(batch, fonte, "Em uso: " + jogo.getServidorEmUso()
                + "      Padrão: " + jogo.getServidorPadrao(), centro, 450, Color.LIGHT_GRAY);

        FormularioDeServidor.Campo ativo = formulario.getCampoAtivo();
        escrever(batch, fonte, "Endereço:", 140, 396, Color.LIGHT_GRAY);
        escrever(batch, fonte, formulario.getEndereco() + cursor(ativo == FormularioDeServidor.Campo.ENDERECO),
                300, 396, Color.WHITE);
        escrever(batch, fonte, "Porta:", 140, 351, Color.LIGHT_GRAY);
        escrever(batch, fonte, formulario.getPorta() + cursor(ativo == FormularioDeServidor.Campo.PORTA),
                300, 351, Color.WHITE);
        escrever(batch, fonte, "HTTPS:", 140, 306, Color.LIGHT_GRAY);
        escrever(batch, fonte, formulario.isHttps() ? "Sim" : "Não", 300, 306,
                formulario.isHttps() ? Color.GREEN : Color.WHITE);

        String aviso = avisoAtual();
        if (aviso != null) {
            escreverCentralizado(batch, fonte, aviso, centro, 262, Color.ORANGE);
        }
        escreverCentralizado(batch, fonte, linhaDoTeste(), centro, 234, corDoTeste());
        escreverCentralizado(batch, fonte, mensagem, centro, 208, corMensagem);

        if (jogo.isToque()) {
            escreverCentralizado(batch, fonte, "Toque no campo para editar   |   Toque em HTTPS para ligar ou desligar",
                    centro, 160, Color.LIGHT_GRAY);
        } else {
            escreverCentralizado(batch, fonte, "Tab ou setas: campo   |   Espaço: liga/desliga HTTPS   |   F5: testar conexão",
                    centro, 160, Color.LIGHT_GRAY);
            escreverCentralizado(batch, fonte, "Enter: salvar   |   F6: restaurar padrão   |   Esc: voltar",
                    centro, 132, Color.LIGHT_GRAY);
        }
    }

    private static String cursor(boolean ativo) {
        return ativo ? "_" : "";
    }

    /** Aviso de HTTP fora da rede local para o que está digitado (se for válido). */
    private String avisoAtual() {
        try {
            return formulario.montar().avisoDeHttp();
        } catch (ConfiguracaoInvalidaException e) {
            return null;
        }
    }

    private String linhaDoTeste() {
        if (teste == null) {
            return "";
        }
        if (teste.isCarregando()) {
            return "Testando " + testado + " ...";
        }
        if (teste.isPronto()) {
            return "Conexão OK: " + testado + " respondeu (status " + teste.getValor() + ").";
        }
        return "Falha no teste: " + teste.getMensagem();
    }

    private Color corDoTeste() {
        if (teste == null || teste.isCarregando()) {
            return Color.LIGHT_GRAY;
        }
        return teste.isPronto() ? Color.GREEN : Color.RED;
    }
}
