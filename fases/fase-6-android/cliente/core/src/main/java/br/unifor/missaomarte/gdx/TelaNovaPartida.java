package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Dificuldade;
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
 * Nome do piloto e dificuldade. Enter inicia a partida, Esc volta ao menu.
 *
 * No modo convidado o nome é digitado, e o M não liga nem desliga o som (é uma
 * letra do nome). No modo logado o nome é o da conta: só se escolhe a
 * dificuldade, e o M volta a ser o atalho do som.
 *
 * No modo toque: "<" e ">" mudam a dificuldade (as mesmas teclas das setas) e,
 * no Android, tocar no nome abre a caixa de texto nativa.
 */
class TelaNovaPartida extends TelaBase {

    private static final String PILOTO_PADRAO = "Piloto Anônimo";
    private static final int MAXIMO_NOME = 20;
    private static final Dificuldade[] DIFICULDADES = Dificuldade.values();

    private static final Retangulo LINHA_NOME = new Retangulo(350, 376, 260, 30);

    private final StringBuilder nome = new StringBuilder();
    private int indiceDificuldade = Dificuldade.MEDIO.ordinal();

    TelaNovaPartida(MissaoMarteJogo jogo) {
        super(jogo);
    }

    @Override
    protected boolean aceitaAtalhoDoSom() {
        return jogo.isLogado();
    }

    @Override
    public boolean keyDown(int tecla) {
        switch (tecla) {
            case Keys.LEFT:
                jogo.getTocador().tocar(Som.SELECIONAR);
                indiceDificuldade = (indiceDificuldade + DIFICULDADES.length - 1) % DIFICULDADES.length;
                return true;
            case Keys.RIGHT:
                jogo.getTocador().tocar(Som.SELECIONAR);
                indiceDificuldade = (indiceDificuldade + 1) % DIFICULDADES.length;
                return true;
            case Keys.BACKSPACE:
                if (!jogo.isLogado() && nome.length() > 0) {
                    nome.deleteCharAt(nome.length() - 1);
                }
                return true;
            case Keys.ENTER:
            case Keys.NUMPAD_ENTER:
                jogo.getTocador().tocar(Som.SELECIONAR);
                iniciar();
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
        if (jogo.isLogado() || Character.isISOControl(caractere) || nome.length() >= MAXIMO_NOME) {
            return false;
        }
        if (Character.isLetterOrDigit(caractere) || caractere == ' ' || caractere == '.' || caractere == '-') {
            nome.append(caractere);
            return true;
        }
        return false;
    }

    /** Texto da caixa nativa: passa pelas mesmas regras da digitação, caractere por caractere. */
    private void definirNome(String texto) {
        nome.setLength(0);
        for (int i = 0; i < texto.length(); i++) {
            keyTyped(texto.charAt(i));
        }
    }

    @Override
    protected boolean aoTocar(float x, float y, int ponteiro) {
        if (!jogo.isLogado() && LINHA_NOME.contem(x, y)) {
            pedirTexto("Nome do piloto", nome.toString(), PILOTO_PADRAO, false,
                    Input.OnscreenKeyboardType.Default, texto -> definirNome(texto.trim()));
            return true;
        }
        return false;
    }

    @Override
    protected List<AreaDeToque> areasDeToque() {
        List<AreaDeToque> areas = new ArrayList<>();
        areas.add(AreaDeToque.botao(500, 312, 50, 36, Keys.LEFT, "<"));
        areas.add(AreaDeToque.botao(556, 312, 50, 36, Keys.RIGHT, ">"));
        areas.add(botaoDoRodape(0, Keys.ESCAPE, "Voltar"));
        areas.add(botaoDoRodape(1, Keys.ENTER, "Decolar"));
        return areas;
    }

    private void iniciar() {
        String piloto = jogo.isLogado() ? jogo.getSessao().nome() : nome.toString().trim();
        if (piloto.isEmpty()) {
            piloto = PILOTO_PADRAO;
        }
        jogo.trocarTela(new TelaPartida(jogo, jogo.novaPartida(piloto, DIFICULDADES[indiceDificuldade])));
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        painel(formas, 180, 150, 440, 290);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        float centro = MissaoMarteJogo.LARGURA / 2f;
        escreverTitulo(batch, fonte, "NOVA MISSÃO", 500);

        escrever(batch, fonte, "Nome do piloto:", 220, 400, Color.LIGHT_GRAY);
        if (jogo.isLogado()) {
            escrever(batch, fonte, jogo.getSessao().nome() + "  (conta)", 360, 400, Color.GREEN);
        } else {
            String exibido = nome.length() == 0 ? "(" + PILOTO_PADRAO + ")" : nome + "_";
            escrever(batch, fonte, exibido, 360, 400, nome.length() == 0 ? Color.GRAY : Color.WHITE);
        }

        escrever(batch, fonte, "Dificuldade:", 220, 340, Color.LIGHT_GRAY);
        escrever(batch, fonte, "<  " + DIFICULDADES[indiceDificuldade] + "  >", 360, 340, Color.ORANGE);

        if (jogo.isToque()) {
            escreverCentralizado(batch, fonte, jogo.isLogado()
                            ? "Vitória ou derrota vai para o servidor  |  < e >: dificuldade"
                            : "Toque no nome para digitar  |  < e >: dificuldade",
                    centro, 200, Color.LIGHT_GRAY);
            return;
        }
        escreverCentralizado(batch, fonte, jogo.isLogado()
                        ? "Vitória ou derrota vai para o servidor  |  Setas: dificuldade"
                        : "Digite o nome  |  Backspace apaga  |  Setas mudam a dificuldade",
                centro, 200, Color.LIGHT_GRAY);
        escreverCentralizado(batch, fonte, "Enter: decolar   |   Esc: voltar ao menu", centro, 170, Color.LIGHT_GRAY);
    }
}
