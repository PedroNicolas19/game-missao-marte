package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.gdx.toque.AreaDeToque;
import br.unifor.missaomarte.gdx.toque.Retangulo;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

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
 *
 * Fase 6 (Android e toque), também num só lugar:
 * <ul>
 *   <li>a tecla Voltar do Android vira Esc antes de chegar à tela ({@link TeclaDoSistema});</li>
 *   <li>no modo toque, tocar numa {@link AreaDeToque} da tela faz o mesmo que a
 *       tecla dela: a tela recebe o mesmo keyDown, então não há um segundo caminho
 *       para cada opção; as áreas com rótulo são desenhadas como botões;</li>
 *   <li>a câmera fica centrada no mundo de 800 x 600, exceto na partida, que usa
 *       a faixa extra do ExtendViewport, à direita, para os botões virtuais.</li>
 * </ul>
 */
abstract class TelaBase extends InputAdapter implements Screen {

    protected final MissaoMarteJogo jogo;
    protected final Escritor escritor = new Escritor();
    private final String nome = getClass().getSimpleName();
    private InputMultiplexer entrada;
    /** Entre show() e hide(). Respostas do servidor que chegam depois disso não trocam de tela. */
    private boolean visivel;
    private final Vector2 ponto = new Vector2();

    /** Fica na frente de tudo: troca a tecla do sistema pela do jogo e reenvia ao multiplexador. */
    private final InputAdapter tradutorDeTeclas = new InputAdapter() {
        @Override
        public boolean keyDown(int tecla) {
            int traduzida = TeclaDoSistema.traduzir(tecla);
            return traduzida != tecla && entrada.keyDown(traduzida);
        }

        @Override
        public boolean keyUp(int tecla) {
            int traduzida = TeclaDoSistema.traduzir(tecla);
            return traduzida != tecla && entrada.keyUp(traduzida);
        }
    };

    protected TelaBase(MissaoMarteJogo jogo) {
        this.jogo = jogo;
    }

    // ----------------------------------------------------------- ciclo de vida

    @Override
    public final void show() {
        log("show()");
        entrada = aceitaAtalhoDoSom()
                ? new InputMultiplexer(tradutorDeTeclas, jogo.getAtalhoDoSom(), this)
                : new InputMultiplexer(tradutorDeTeclas, this);
        Gdx.input.setInputProcessor(entrada);
        visivel = true;
        aoMostrar();
    }

    @Override
    public final void render(float delta) {
        atualizar(delta);

        // A janela inteira fica preta; só o mundo visível recebe o fundo.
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
        if (jogo.isToque()) {
            desenharBotoesDeToque(formas);
        }
        formas.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.begin();
        desenharTextos(batch, jogo.getFonte());
        if (jogo.isToque()) {
            desenharRotulosDeToque(batch, jogo.getFonte());
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    @Override
    public final void resize(int largura, int altura) {
        log("resize(" + largura + ", " + altura + ")");
        Viewport viewport = jogo.getViewport();
        viewport.update(largura, altura, true);
        // O update(true) centraliza a câmera no mundo visível. No FitViewport ele
        // é sempre 800 x 600. No ExtendViewport pode ser mais largo: as telas comuns
        // ficam no meio, e a partida encosta à esquerda, deixando a faixa extra à direita.
        Camera camera = viewport.getCamera();
        camera.position.set(usaFaixaExtra() ? viewport.getWorldWidth() / 2f : MissaoMarteJogo.LARGURA / 2f,
                MissaoMarteJogo.ALTURA / 2f, 0f);
        camera.update();
        aoRedimensionar(viewport.getWorldWidth());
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

    // ------------------------------------------------------------------ toque

    @Override
    public final boolean touchDown(int telaX, int telaY, int ponteiro, int botao) {
        if (!jogo.isToque()) {
            return false; // sem modo toque, o desktop ignora o mouse, como na Fase 5
        }
        Vector2 mundo = paraMundo(telaX, telaY);
        if (aoTocar(mundo.x, mundo.y, ponteiro)) {
            return true;
        }
        AreaDeToque area = AreaDeToque.em(areasDeToque(), mundo.x, mundo.y);
        if (area == null) {
            return false;
        }
        log("toque -> " + Input.Keys.toString(area.tecla()));
        pressionarTecla(area.tecla());
        return true;
    }

    @Override
    public final boolean touchUp(int telaX, int telaY, int ponteiro, int botao) {
        return jogo.isToque() && aoSoltar(ponteiro);
    }

    @Override
    public final boolean touchDragged(int telaX, int telaY, int ponteiro) {
        if (!jogo.isToque()) {
            return false;
        }
        Vector2 mundo = paraMundo(telaX, telaY);
        return aoArrastar(mundo.x, mundo.y, ponteiro);
    }

    /** Faz o mesmo que apertar e soltar a tecla: passa pelo multiplexador (atalho do som incluído). */
    protected void pressionarTecla(int tecla) {
        entrada.keyDown(tecla);
        entrada.keyUp(tecla);
    }

    /**
     * De pixels da tela (origem em cima) para o mundo (origem embaixo), com a
     * câmera e as faixas do viewport atual: o "unproject".
     */
    private Vector2 paraMundo(int telaX, int telaY) {
        ponto.set(telaX, telaY);
        return jogo.getViewport().unproject(ponto);
    }

    /**
     * Abre a caixa de texto nativa, se a plataforma usa (Android). O texto chega
     * depois, na thread de desenho, e só é aplicado se a tela ainda está visível.
     *
     * @return false se a plataforma digita pelo teclado (nada foi aberto)
     */
    protected boolean pedirTexto(String titulo, String textoAtual, String dica, boolean senha,
                                 Input.OnscreenKeyboardType tipo, Consumer<String> aoConfirmar) {
        if (!jogo.getPlataforma().caixaDeTextoNativa()) {
            return false;
        }
        CaixaDeTexto.pedir(titulo, textoAtual, dica, senha, tipo, texto -> {
            if (isVisivel()) {
                aoConfirmar.accept(texto);
            }
        });
        return true;
    }

    private void desenharBotoesDeToque(ShapeRenderer formas) {
        for (AreaDeToque area : areasDeToque()) {
            if (area.isBotao()) {
                desenharBotao(formas, area.retangulo(), false);
            }
        }
    }

    private void desenharRotulosDeToque(SpriteBatch batch, BitmapFont fonte) {
        for (AreaDeToque area : areasDeToque()) {
            if (area.isBotao()) {
                Retangulo r = area.retangulo();
                escreverCentralizado(batch, fonte, area.rotulo(), r.centroX(), r.centroY(), Color.WHITE);
            }
        }
    }

    /** Botão de toque: borda laranja e fundo escuro translúcido (mais claro se pressionado). */
    protected void desenharBotao(ShapeRenderer formas, Retangulo r, boolean pressionado) {
        formas.setColor(1f, 0.55f, 0.1f, pressionado ? 0.95f : 0.7f);
        formas.rect(r.x(), r.y(), r.largura(), r.altura());
        float alfa = pressionado ? 0.45f : 0.7f;
        formas.setColor(pressionado ? 0.35f : 0.05f, pressionado ? 0.2f : 0.05f, 0.08f, alfa);
        formas.rect(r.x() + 2, r.y() + 2, r.largura() - 4, r.altura() - 4);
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

    /**
     * Regiões tocáveis da tela no modo toque, em coordenadas do mundo. Cada uma
     * leva a uma tecla que a tela já trata. Pode mudar conforme o estado da tela.
     */
    protected List<AreaDeToque> areasDeToque() {
        return Collections.emptyList();
    }

    /** Dedo apoiado. @return true se a tela tratou (as áreas de toque não são consultadas) */
    protected boolean aoTocar(float x, float y, int ponteiro) {
        return false;
    }

    protected boolean aoSoltar(int ponteiro) {
        return false;
    }

    protected boolean aoArrastar(float x, float y, int ponteiro) {
        return false;
    }

    /** true: a câmera encosta o mundo à esquerda e a faixa extra do ExtendViewport fica à direita. */
    protected boolean usaFaixaExtra() {
        return false;
    }

    /** Depois de cada resize. @param larguraDoMundo 800 no FitViewport; pode ser maior no ExtendViewport */
    protected void aoRedimensionar(float larguraDoMundo) {
    }

    protected void aoEsconder() {
    }

    /** Avança animações e contadores. Chamado antes de desenhar. */
    protected void atualizar(float delta) {
    }

    /** Fundo em todo o mundo visível (800 x 600 no FitViewport). Chamado com o SpriteBatch aberto. */
    protected void desenharFundo(SpriteBatch batch) {
        Viewport viewport = jogo.getViewport();
        Camera camera = viewport.getCamera();
        float largura = viewport.getWorldWidth();
        float altura = viewport.getWorldHeight();
        batch.draw(jogo.getRecursos().regiao(Imagem.FUNDO), camera.position.x - largura / 2f,
                camera.position.y - altura / 2f, largura, altura);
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

    /**
     * Texto de ajuda conforme a entrada: no modo toque, fala dos botões; no
     * teclado, das teclas (Fase 6).
     */
    protected String dica(String teclado, String toque) {
        return jogo.isToque() ? toque : teclado;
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

    /**
     * Botão de toque na faixa de baixo da tela, contando da direita para a
     * esquerda (posição 0 é o mais à direita).
     */
    protected static AreaDeToque botaoDoRodape(int posicao, int tecla, String rotulo) {
        float largura = 150f;
        float x = MissaoMarteJogo.LARGURA - 12f - largura - posicao * (largura + 10f);
        return AreaDeToque.botao(x, 8f, largura, 44f, tecla, rotulo);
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
