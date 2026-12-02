package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.FalhaNoRankingException;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Menu principal: 1 Jogar, 2 Ver ranking, 3 Limpar ranking, 4 Sair. */
class TelaMenu extends TelaBase {

    private static final String[] OPCOES = {
            "1. Iniciar nova missão",
            "2. Ver ranking Top 5",
            "3. Limpar ranking",
            "4. Sair do jogo"
    };

    /** Resultado da última opção que não troca de tela (limpar o ranking). */
    private String aviso = "";

    TelaMenu(MissaoMarteJogo jogo) {
        super(jogo);
    }

    @Override
    public boolean keyDown(int tecla) {
        switch (tecla) {
            case Keys.NUM_1:
            case Keys.NUMPAD_1:
                jogo.trocarTela(new TelaNovaPartida(jogo));
                return true;
            case Keys.NUM_2:
            case Keys.NUMPAD_2:
                jogo.trocarTela(new TelaRanking(jogo, null));
                return true;
            case Keys.NUM_3:
            case Keys.NUMPAD_3:
                limparRanking();
                return true;
            case Keys.NUM_4:
            case Keys.NUMPAD_4:
            case Keys.ESCAPE:
                Gdx.app.exit();
                return true;
            default:
                return false;
        }
    }

    private void limparRanking() {
        try {
            jogo.getServicoRanking().limpar();
            aviso = "Ranking apagado.";
        } catch (FalhaNoRankingException e) {
            aviso = "Não foi possível apagar o ranking: " + e.getMessage();
        }
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        escreverTitulo(batch, fonte, "MISSÃO MARTE UNIFOR", 480);
        escreverCentralizado(batch, fonte, "Pilote sua nave, salve os passageiros e desvie dos perigos!",
                MissaoMarteJogo.LARGURA / 2f, 430, Color.LIGHT_GRAY);

        float y = 360;
        for (String opcao : OPCOES) {
            escrever(batch, fonte, opcao, 300, y, Color.WHITE);
            y -= 32;
        }
        escreverCentralizado(batch, fonte, aviso, MissaoMarteJogo.LARGURA / 2f, 170, Color.YELLOW);
        escreverCentralizado(batch, fonte, "Tecle o número da opção", MissaoMarteJogo.LARGURA / 2f, 80, Color.GRAY);
    }
}
