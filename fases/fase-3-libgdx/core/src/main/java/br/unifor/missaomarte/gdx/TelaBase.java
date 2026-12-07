package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Base de todas as telas (padrão Template Method). Faz o que é igual em todas:
 * registra o ciclo de vida no log, instala o InputProcessor em show() e o remove
 * em hide(), atualiza o viewport em resize() e, a cada quadro, aplica o viewport,
 * passa a projeção da câmera ao ShapeRenderer e ao SpriteBatch e abre um de cada
 * vez (formas primeiro, texto por cima).
 *
 * Cada tela só implementa os passos que mudam: desenharFormas, desenharTextos e
 * os métodos de teclado do InputAdapter.
 */
abstract class TelaBase extends InputAdapter implements Screen {

    private static final Color FUNDO = new Color(0.08f, 0.05f, 0.07f, 1f);

    protected final MissaoMarteJogo jogo;
    private final String nome = getClass().getSimpleName();
    private final GlyphLayout medidor = new GlyphLayout();

    protected TelaBase(MissaoMarteJogo jogo) {
        this.jogo = jogo;
    }

    // ----------------------------------------------------------- ciclo de vida

    @Override
    public final void show() {
        log("show()");
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public final void render(float delta) {
        // A janela inteira fica preta; só o mundo de 800 x 600 recebe a cor de fundo.
        // Assim as faixas que o FitViewport deixa ao redimensionar ficam visíveis.
        ScreenUtils.clear(Color.BLACK);
        Viewport viewport = jogo.getViewport();
        viewport.apply();
        Matrix4 projecao = viewport.getCamera().combined;

        ShapeRenderer formas = jogo.getFormas();
        formas.setProjectionMatrix(projecao);
        formas.begin(ShapeRenderer.ShapeType.Filled);
        formas.setColor(FUNDO);
        formas.rect(0, 0, MissaoMarteJogo.LARGURA, MissaoMarteJogo.ALTURA);
        desenharFormas(formas);
        formas.end();

        SpriteBatch batch = jogo.getBatch();
        batch.setProjectionMatrix(projecao);
        batch.begin();
        desenharTextos(batch, jogo.getFonte());
        batch.end();
    }

    @Override
    public final void resize(int largura, int altura) {
        log("resize(" + largura + ", " + altura + ")");
        // true: centraliza a câmera no mundo de 800 x 600.
        jogo.getViewport().update(largura, altura, true);
    }

    @Override
    public final void pause() {
        log("pause()");
    }

    @Override
    public final void resume() {
        log("resume()");
    }

    @Override
    public final void hide() {
        log("hide()");
        if (Gdx.input.getInputProcessor() == this) {
            Gdx.input.setInputProcessor(null);
        }
    }

    /** As telas não criam recursos próprios (são todos do jogo), então só registram a chamada. */
    @Override
    public final void dispose() {
        log("dispose()");
    }

    // ------------------------------------------------------- passos das telas

    /** Retângulos da tela. Chamado com o ShapeRenderer já aberto. */
    protected void desenharFormas(ShapeRenderer formas) {
    }

    /** Textos da tela. Chamado com o SpriteBatch já aberto, depois das formas. */
    protected abstract void desenharTextos(SpriteBatch batch, BitmapFont fonte);

    // ---------------------------------------------------------- utilitários

    /** Escreve um texto com o topo em y (o draw do BitmapFont usa o y como topo do texto). */
    protected void escrever(SpriteBatch batch, BitmapFont fonte, String texto, float x, float y, Color cor) {
        fonte.setColor(cor);
        fonte.draw(batch, texto, x, y);
    }

    /**
     * Escreve um texto quebrando linhas para caber na largura.
     *
     * @return altura ocupada pelo texto
     */
    protected float escreverComQuebra(SpriteBatch batch, BitmapFont fonte, String texto,
                                      float x, float y, float largura, Color cor) {
        medidor.setText(fonte, texto, cor, largura, Align.left, true);
        fonte.draw(batch, medidor, x, y);
        return medidor.height;
    }

    /** Escreve um texto centralizado no ponto (centroX, centroY). */
    protected void escreverCentralizado(SpriteBatch batch, BitmapFont fonte, String texto,
                                        float centroX, float centroY, Color cor) {
        fonte.setColor(cor);
        medidor.setText(fonte, texto);
        fonte.draw(batch, medidor, centroX - medidor.width / 2f, centroY + medidor.height / 2f);
    }

    /** Título grande centralizado na horizontal. */
    protected void escreverTitulo(SpriteBatch batch, BitmapFont fonte, String texto, float centroY) {
        fonte.getData().setScale(2f);
        escreverCentralizado(batch, fonte, texto, MissaoMarteJogo.LARGURA / 2f, centroY, Color.ORANGE);
        fonte.getData().setScale(1f);
    }

    protected void log(String mensagem) {
        Gdx.app.log(nome, mensagem);
    }
}
