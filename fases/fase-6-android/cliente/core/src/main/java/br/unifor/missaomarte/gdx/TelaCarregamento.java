package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Tela de carregamento (desafio opcional 2): chama AssetManager.update() a cada
 * quadro e mostra a barra de progresso. Os arquivos são pequenos e carregam quase
 * na hora; por isso a tela fica pelo menos MINIMO segundos, para dar para ver.
 */
class TelaCarregamento extends TelaBase {

    private static final float MINIMO = 0.6f;
    private static final float BARRA_X = 200f;
    private static final float BARRA_Y = 280f;
    private static final float BARRA_LARGURA = 400f;
    private static final float BARRA_ALTURA = 24f;

    private float tempo;
    private boolean prontos;

    TelaCarregamento(MissaoMarteJogo jogo) {
        super(jogo);
    }

    @Override
    protected void atualizar(float delta) {
        tempo += delta;
        prontos = jogo.getRecursos().atualizarCarga();
        if (prontos && tempo >= MINIMO) {
            jogo.getTocador().iniciarMusica();
            jogo.trocarTela(new TelaMenu(jogo));
        }
    }

    /** O fundo ainda não foi carregado: só a cor. */
    @Override
    protected void desenharFundo(SpriteBatch batch) {
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        float progresso = prontos ? 1f : jogo.getRecursos().getProgresso();
        formas.setColor(0.08f, 0.05f, 0.12f, 1f);
        formas.rect(0, 0, MissaoMarteJogo.LARGURA, MissaoMarteJogo.ALTURA);
        formas.setColor(0.25f, 0.22f, 0.3f, 1f);
        formas.rect(BARRA_X, BARRA_Y, BARRA_LARGURA, BARRA_ALTURA);
        formas.setColor(0.95f, 0.55f, 0.2f, 1f);
        formas.rect(BARRA_X, BARRA_Y, BARRA_LARGURA * progresso, BARRA_ALTURA);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        escreverTitulo(batch, fonte, "MISSÃO MARTE UNIFOR", 400);
        int porcento = Math.round((prontos ? 1f : jogo.getRecursos().getProgresso()) * 100);
        escreverCentralizado(batch, fonte, "Carregando imagens e sons... " + porcento + "%",
                MissaoMarteJogo.LARGURA / 2f, 250, Color.LIGHT_GRAY);
    }
}
