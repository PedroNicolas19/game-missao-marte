package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Dificuldade;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Nome do piloto e dificuldade. Enter inicia a partida, Esc volta ao menu. */
class TelaNovaPartida extends TelaBase {

    private static final String PILOTO_PADRAO = "Piloto Anônimo";
    private static final int MAXIMO_NOME = 20;
    private static final Dificuldade[] DIFICULDADES = Dificuldade.values();

    private final StringBuilder nome = new StringBuilder();
    private int indiceDificuldade = Dificuldade.MEDIO.ordinal();

    TelaNovaPartida(MissaoMarteJogo jogo) {
        super(jogo);
    }

    @Override
    public boolean keyDown(int tecla) {
        switch (tecla) {
            case Keys.LEFT:
                indiceDificuldade = (indiceDificuldade + DIFICULDADES.length - 1) % DIFICULDADES.length;
                return true;
            case Keys.RIGHT:
                indiceDificuldade = (indiceDificuldade + 1) % DIFICULDADES.length;
                return true;
            case Keys.BACKSPACE:
                if (nome.length() > 0) {
                    nome.deleteCharAt(nome.length() - 1);
                }
                return true;
            case Keys.ENTER:
            case Keys.NUMPAD_ENTER:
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
        if (Character.isISOControl(caractere) || nome.length() >= MAXIMO_NOME) {
            return false;
        }
        if (Character.isLetterOrDigit(caractere) || caractere == ' ' || caractere == '.' || caractere == '-') {
            nome.append(caractere);
            return true;
        }
        return false;
    }

    private void iniciar() {
        String piloto = nome.toString().trim();
        if (piloto.isEmpty()) {
            piloto = PILOTO_PADRAO;
        }
        jogo.trocarTela(new TelaPartida(jogo, jogo.novaPartida(piloto, DIFICULDADES[indiceDificuldade])));
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        float centro = MissaoMarteJogo.LARGURA / 2f;
        escreverTitulo(batch, fonte, "NOVA MISSÃO", 500);

        escrever(batch, fonte, "Nome do piloto:", 220, 400, Color.LIGHT_GRAY);
        String exibido = nome.length() == 0 ? "(" + PILOTO_PADRAO + ")" : nome + "_";
        escrever(batch, fonte, exibido, 360, 400, nome.length() == 0 ? Color.GRAY : Color.WHITE);

        escrever(batch, fonte, "Dificuldade:", 220, 340, Color.LIGHT_GRAY);
        escrever(batch, fonte, "<  " + DIFICULDADES[indiceDificuldade] + "  >", 360, 340, Color.ORANGE);

        escreverCentralizado(batch, fonte, "Digite o nome  |  Backspace apaga  |  Setas mudam a dificuldade",
                centro, 200, Color.GRAY);
        escreverCentralizado(batch, fonte, "Enter: decolar   |   Esc: voltar ao menu", centro, 170, Color.GRAY);
    }
}
