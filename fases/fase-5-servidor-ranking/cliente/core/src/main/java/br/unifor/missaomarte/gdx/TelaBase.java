package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Base de todas as telas (padrão Template Method). Faz o que é igual em todas:
 * registra o ciclo de vida no log, instala a entrada em show() (com o atalho do
 * som na frente) e a remove em hide(), atualiza o viewport em resize() e, a cada
 * quadro, desenha em camadas com a mesma projeção:
 *
 * <ol>
 *   <li>SpriteBatch: fundo e mundo (sprites);</li>
 *   <li>ShapeRenderer com mistura (blending): painéis translúcidos, barras e flash;</li>
 *   <li>SpriteBatch: ícones e textos do HUD, por cima de tudo.</li>
 * </ol>
 *
 * O SpriteBatch e o ShapeRenderer nunca ficam abertos ao mesmo tempo. Cada tela
 * só implementa os passos que mudam.
 */
abstract class TelaBase extends InputAdapter implements Screen {

    protected final MissaoMarteJogo jogo;
    protected final Escritor escritor = new Escritor();
    private final String nome = getClass().getSimpleName();
    private InputMultiplexer entrada;
    /** Entre show() e hide(). Respostas do servidor que chegam depois disso não trocam de tela. */
    private boolean visivel;

    protected TelaBase(MissaoMarteJogo jogo) {
        this.jogo = jogo;
    }

    // ----------------------------------------------------------- ciclo de vida

    @Override
    public final void show() {
        log("show()");
        entrada = aceitaAtalhoDoSom()
                ? new InputMultiplexer(jogo.getAtalhoDoSom(), this)
                : new InputMultiplexer(this);
        Gdx.input.setInputProcessor(entrada);
        visivel = true;
        aoMostrar();
    }

    @Override
    public final void render(float delta) {
        atualizar(delta);

        // A janela inteira fica preta; só o mundo de 800 x 600 recebe o fundo.
        // Assim as faixas que o FitViewport deixa ao redimensionar ficam visíveis.
        ScreenUtils.clear(Color.BLACK);
        Viewport viewport = jogo.getViewport();
        viewport.apply();
        Matrix4 projecao = viewport.getCamera().combined;

        SpriteBatch batch = jogo.getBatch();
        batch.setProjectionMatrix(projecao);
        batch.begin();
        desenharFundo(batch);
        desenharMundo(batch);
        batch.end();

        ShapeRenderer formas = jogo.getFormas();
        formas.setProjectionMatrix(projecao);
        // Sem isso, o alfa das cores é ignorado e os painéis ficam opacos.
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        formas.begin(ShapeRenderer.ShapeType.Filled);
        desenharFormas(formas);
        formas.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.begin();
        desenharTextos(batch, jogo.getFonte());
        batch.setColor(Color.WHITE);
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
        visivel = false;
        if (Gdx.input.getInputProcessor() == entrada) {
            Gdx.input.setInputProcessor(null);
        }
        aoEsconder();
    }

    /** As telas não criam recursos próprios (são todos do jogo), então só registram a chamada. */
    @Override
    public final void dispose() {
        log("dispose()");
    }

    // ------------------------------------------------------- passos das telas

    protected boolean isVisivel() {
        return visivel;
    }

    /** Se a tecla M liga e desliga o som nesta tela. */
    protected boolean aceitaAtalhoDoSom() {
        return true;
    }

    protected void aoMostrar() {
    }

    protected void aoEsconder() {
    }

    /** Avança animações e contadores. Chamado antes de desenhar. */
    protected void atualizar(float delta) {
    }

    /** Fundo 800 x 600. Chamado com o SpriteBatch aberto. */
    protected void desenharFundo(SpriteBatch batch) {
        batch.draw(jogo.getRecursos().regiao(Imagem.FUNDO), 0, 0, MissaoMarteJogo.LARGURA, MissaoMarteJogo.ALTURA);
    }

    /** Sprites da tela. Chamado com o SpriteBatch aberto, depois do fundo. */
    protected void desenharMundo(SpriteBatch batch) {
    }

    /** Formas (podem ser translúcidas). Chamado com o ShapeRenderer aberto e a mistura ligada. */
    protected void desenharFormas(ShapeRenderer formas) {
    }

    /** Ícones e textos, por cima de tudo. Chamado com o SpriteBatch aberto. */
    protected abstract void desenharTextos(SpriteBatch batch, BitmapFont fonte);

    // ---------------------------------------------------------- utilitários

    protected void escrever(SpriteBatch batch, BitmapFont fonte, String texto, float x, float y, Color cor) {
        escritor.escrever(batch, fonte, texto, x, y, cor);
    }

    protected void escreverCentralizado(SpriteBatch batch, BitmapFont fonte, String texto,
                                        float centroX, float centroY, Color cor) {
        escritor.escreverCentralizado(batch, fonte, texto, centroX, centroY, cor);
    }

    /** Título grande centralizado na horizontal. */
    protected void escreverTitulo(SpriteBatch batch, BitmapFont fonte, String texto, float centroY) {
        fonte.getData().setScale(2f);
        escreverCentralizado(batch, fonte, texto, MissaoMarteJogo.LARGURA / 2f, centroY, Color.ORANGE);
        fonte.getData().setScale(1f);
    }

    /** Painel escuro translúcido. */
    protected void painel(ShapeRenderer formas, float x, float y, float largura, float altura) {
        formas.setColor(0f, 0f, 0f, 0.55f);
        formas.rect(x, y, largura, altura);
    }

    protected void log(String mensagem) {
        Gdx.app.log(nome, mensagem);
    }
}
