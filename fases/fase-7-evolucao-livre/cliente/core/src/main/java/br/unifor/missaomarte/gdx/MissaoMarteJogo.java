package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.FabricaMissao;
import br.unifor.missaomarte.aplicacao.ModoDeJogo;
import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.aplicacao.ServicoRanking;
import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoDoServidor;
import br.unifor.missaomarte.aplicacao.servidor.EnderecoDoServidor;
import br.unifor.missaomarte.aplicacao.servidor.ServidorDoJogo;
import br.unifor.missaomarte.aplicacao.servidor.Sessao;
import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Missao;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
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
 *
 * Fase 6: o mesmo jogo roda no desktop e no Android. O que muda entre as duas
 * chega pronto do lançador: a {@link Plataforma} (toque, caixa de texto nativa)
 * e o {@link EnderecoDoServidor}, que o jogador pode trocar pela tela de
 * configuração. No modo toque o viewport é um ExtendViewport, que usa a largura
 * extra das telas de celular para os botões virtuais.
 */
public class MissaoMarteJogo extends Game {

    /**
     * Tamanho do mundo. Sem toque, o FitViewport mantém essa proporção ao
     * redimensionar a janela. No modo toque, o ExtendViewport garante pelo menos
     * isso e estende a largura em telas mais largas.
     */
    public static final int LARGURA = 800;
    public static final int ALTURA = 600;

    /** O mapa da partida vai de -5 a 5 (11 x 11), como pede a fase. */
    static final int TAMANHO_MAPA = 5;

    private static final String TAG = "MissaoMarteJogo";

    private final FabricaMissao fabricaMissao;
    private final ServicoRanking servicoRanking;
    private final ServidorDoJogo servidor;
    private final EnderecoDoServidor endereco;
    private final Clock relogio;
    private final boolean comAudio;
    private final Plataforma plataforma;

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

    /**
     * @param endereco   o servidor em uso (o mesmo que o adaptador HTTP consulta)
     * @param comAudio   false em máquinas sem dispositivo de som: nenhum som é carregado nem tocado
     * @param plataforma toque e caixa de texto nativa
     */
    public MissaoMarteJogo(FabricaMissao fabricaMissao, ServicoRanking servicoRanking, ServidorDoJogo servidor,
                           EnderecoDoServidor endereco, Clock relogio, boolean comAudio, Plataforma plataforma) {
        this.fabricaMissao = fabricaMissao;
        this.servicoRanking = servicoRanking;
        this.servidor = servidor;
        this.endereco = endereco;
        this.relogio = relogio;
        this.comAudio = comAudio;
        this.plataforma = plataforma;
    }

    // ------------------------------------------------------------ ciclo de vida

    @Override
    public void create() {
        Gdx.app.log(TAG, "create() toque=" + plataforma.toque());
        camera = new OrthographicCamera();
        viewport = plataforma.toque()
                ? new ExtendViewport(LARGURA, ALTURA, camera)
                : new FitViewport(LARGURA, ALTURA, camera);
        // Sem isso, a tecla Voltar do Android fecha o aplicativo em vez de chegar às telas.
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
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

    /** Monta uma partida nova com o mapa padrão, no modo escolhido (Fase 7). */
    Partida novaPartida(String piloto, Dificuldade dificuldade, ModoDeJogo modo) {
        Missao missao = fabricaMissao.criar(dificuldade, new Mapa(TAMANHO_MAPA), modo);
        return new Partida(piloto, dificuldade, modo, missao, servicoRanking, relogio);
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

    // ------------------------------------------------------------- servidor

    ConfiguracaoDoServidor getServidorEmUso() {
        return endereco.atual();
    }

    ConfiguracaoDoServidor getServidorPadrao() {
        return endereco.getPadrao();
    }

    /**
     * Passa a usar outro servidor, na hora (o adaptador HTTP consulta o endereço a
     * cada requisição). Se mudou e havia sessão, ela é encerrada: o token só vale
     * no servidor que o emitiu.
     *
     * @return true se a sessão foi encerrada
     */
    boolean trocarServidor(ConfiguracaoDoServidor novo) {
        boolean mudou = !novo.equals(endereco.atual());
        endereco.salvar(novo);
        log("servidor em uso: " + novo);
        return mudou && encerrarSessaoPelaTroca();
    }

    /** @return true se a sessão foi encerrada (o padrão é outro servidor) */
    boolean restaurarServidorPadrao() {
        boolean mudou = !endereco.getPadrao().equals(endereco.atual());
        endereco.restaurarPadrao();
        log("servidor restaurado ao padrão: " + endereco.atual());
        return mudou && encerrarSessaoPelaTroca();
    }

    private boolean encerrarSessaoPelaTroca() {
        if (sessao == null) {
            return false;
        }
        log("servidor trocado: sessão encerrada");
        sessao = null;
        return true;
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

    boolean isToque() { return plataforma.toque(); }
    Plataforma getPlataforma() { return plataforma; }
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
