package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.FabricaMissao;
import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.aplicacao.ServicoRanking;
import br.unifor.missaomarte.aplicacao.servidor.ServidorDoJogo;
import br.unifor.missaomarte.aplicacao.servidor.Sessao;
import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Missao;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.time.Clock;

/**
 * Classe principal do libGDX. Cria uma única vez os recursos que as telas
 * compartilham (câmera, viewport, SpriteBatch, ShapeRenderer, fonte, imagens e
 * sons), troca a tela atual (padrão State) e libera tudo no dispose(). As telas
 * não criam nem liberam texturas.
 *
 * Não monta as próprias dependências: a fábrica, o serviço de ranking local, o
 * servidor (porta ServidorDoJogo) e o relógio chegam pelo construtor, criados
 * pelo launcher (injeção de dependência).
 *
 * Guarda também o modo do jogo: sem sessão, modo convidado (ranking local, como
 * na Fase 4); com sessão, modo logado (ranking global e histórico no servidor).
 * A sessão só existe na memória.
 */
public class MissaoMarteJogo extends Game {

    /** Tamanho do mundo. O FitViewport mantém essa proporção ao redimensionar a janela. */
    public static final int LARGURA = 800;
    public static final int ALTURA = 600;

    /** O mapa da partida vai de -5 a 5 (11 x 11), como pede a fase. */
    static final int TAMANHO_MAPA = 5;

    private static final String TAG = "MissaoMarteJogo";

    private final FabricaMissao fabricaMissao;
    private final ServicoRanking servicoRanking;
    private final ServidorDoJogo servidor;
    private final Clock relogio;
    private final boolean comAudio;

    /** null = modo convidado. */
    private Sessao sessao;
    /** Aviso para o menu mostrar uma vez (por exemplo, sessão expirada). */
    private String avisoPendente;

    private OrthographicCamera camera;
    private Viewport viewport;
    private SpriteBatch batch;
    private ShapeRenderer formas;
    private BitmapFont fonte;
    private Recursos recursos;
    private TocadorDeSom tocador;
    private AtalhoDoSom atalhoDoSom;

    /** @param comAudio false em máquinas sem dispositivo de som: nenhum som é carregado nem tocado */
    public MissaoMarteJogo(FabricaMissao fabricaMissao, ServicoRanking servicoRanking, ServidorDoJogo servidor,
                           Clock relogio, boolean comAudio) {
        this.fabricaMissao = fabricaMissao;
        this.servicoRanking = servicoRanking;
        this.servidor = servidor;
        this.relogio = relogio;
        this.comAudio = comAudio;
    }

    // ------------------------------------------------------------ ciclo de vida

    @Override
    public void create() {
        Gdx.app.log(TAG, "create()");
        camera = new OrthographicCamera();
        viewport = new FitViewport(LARGURA, ALTURA, camera);
        batch = new SpriteBatch();
        formas = new ShapeRenderer();
        fonte = new BitmapFont();
        // A fonte padrão é um bitmap de 15 px; com filtro linear ela fica menos serrilhada quando ampliada.
        fonte.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        recursos = new Recursos(comAudio);
        recursos.enfileirar();
        tocador = new TocadorDeSom(recursos);
        atalhoDoSom = new AtalhoDoSom(tocador);
        trocarTela(new TelaCarregamento(this));
    }

    @Override
    public void resize(int largura, int altura) {
        Gdx.app.log(TAG, "resize(" + largura + ", " + altura + ")");
        super.resize(largura, altura);
    }

    @Override
    public void pause() {
        Gdx.app.log(TAG, "pause()");
        super.pause();
    }

    @Override
    public void resume() {
        Gdx.app.log(TAG, "resume()");
        super.resume();
    }

    /**
     * O Game.dispose() só chama hide() da tela atual. Por isso o jogo descarta a
     * tela e depois os recursos que ele mesmo criou.
     */
    @Override
    public void dispose() {
        Gdx.app.log(TAG, "dispose()");
        Screen atual = getScreen();
        super.dispose();
        if (atual != null) {
            atual.dispose();
        }
        batch.dispose();
        formas.dispose();
        fonte.dispose();
        recursos.dispose();
    }

    // ---------------------------------------------------------------- telas

    /** Troca a tela (hide da antiga, show e resize da nova) e descarta a antiga. */
    void trocarTela(Screen nova) {
        Screen antiga = getScreen();
        setScreen(nova);
        if (antiga != null) {
            antiga.dispose();
        }
    }

    /** Troca a tela sem descartar a antiga, que vai voltar depois (pausa). */
    void trocarTelaMantendo(Screen nova) {
        setScreen(nova);
    }

    /** Monta uma partida nova com o mapa padrão. */
    Partida novaPartida(String piloto, Dificuldade dificuldade) {
        Missao missao = fabricaMissao.criar(dificuldade, new Mapa(TAMANHO_MAPA));
        return new Partida(piloto, dificuldade, missao, servicoRanking, relogio);
    }

    // ---------------------------------------------------------------- modos

    boolean isLogado() {
        return sessao != null;
    }

    Sessao getSessao() {
        return sessao;
    }

    void entrarNaConta(Sessao nova) {
        log("sessão iniciada: " + nova); // o toString da Sessao não mostra o token
        sessao = nova;
    }

    void sairDaConta() {
        log("sessão encerrada pelo jogador");
        sessao = null;
    }

    /** Resposta 401 em rota protegida: o token venceu. Descarta a sessão e volta ao modo convidado. */
    void sessaoExpirada() {
        if (sessao != null) {
            log("sessão expirada: voltando ao modo convidado");
            sessao = null;
            avisoPendente = "Sua sessão expirou. Entre novamente para usar o ranking global.";
        }
    }

    /** @return o aviso pendente (ou null), que deixa de estar pendente */
    String retirarAviso() {
        String aviso = avisoPendente;
        avisoPendente = null;
        return aviso;
    }

    private void log(String mensagem) {
        Gdx.app.log(TAG, mensagem);
    }

    ServicoRanking getServicoRanking() { return servicoRanking; }
    ServidorDoJogo getServidor() { return servidor; }
    Viewport getViewport() { return viewport; }
    SpriteBatch getBatch() { return batch; }
    ShapeRenderer getFormas() { return formas; }
    BitmapFont getFonte() { return fonte; }
    Recursos getRecursos() { return recursos; }
    TocadorDeSom getTocador() { return tocador; }
    AtalhoDoSom getAtalhoDoSom() { return atalhoDoSom; }
}
