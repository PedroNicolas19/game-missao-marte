package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.Acao;
import br.unifor.missaomarte.aplicacao.OcorrenciaTurno;
import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.aplicacao.ResultadoTurno;
import br.unifor.missaomarte.aplicacao.ResumoPartida;
import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.StatusMissao;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.List;
import java.util.Random;

/**
 * Tela da partida. O jogo continua por turnos: cada tecla válida é um turno
 * processado na hora pela Partida; o que anda e se anima é só o desenho.
 *
 * Nenhuma regra fica aqui. A tela converte a tecla em Acao, chama a Partida e
 * reage às ocorrências que ela devolve (som, efeito, texto flutuante). A colisão
 * continua sendo decidida pelo domínio (mesma casa); a tela só mostra a resposta.
 */
class TelaPartida extends TelaBase {

    private static final float CELULA = 46f;
    private static final float MAPA_X = 16f;

    private final Partida partida;
    private final Missao missao;
    private final MapaGeometria geometria;
    private final PosicoesVisuais posicoes = new PosicoesVisuais();
    private final DesenhistaDoMundo desenhista;
    private final Hud hud;
    private final Efeitos efeitos = new Efeitos();
    private final RepeticaoDeTecla repeticao = new RepeticaoDeTecla();
    private final Tremor tremor = new Tremor(new Random());
    private final Temporizador flash = new Temporizador();
    private final Temporizador piscar = new Temporizador();

    private List<String> mensagens = List.of("Boa missão! Resgate todos e volte à plataforma L.");
    /** Preenchido uma única vez, quando a missão é cumprida (é aí que o ranking é gravado). */
    private ResumoPartida resumo;
    private float tempo;
    private float rotacaoNave;
    /** Tecla de movimento segurada (para a repetição) ou -1. */
    private int teclaSegurada = -1;
    private Acao acaoSegurada;

    TelaPartida(MissaoMarteJogo jogo, Partida partida) {
        super(jogo);
        this.partida = partida;
        this.missao = partida.getMissao();
        Mapa mapa = missao.getMapa();
        float lado = (mapa.getMaxY() - mapa.getMinY() + 1) * CELULA;
        float topoLivre = MissaoMarteJogo.ALTURA - Hud.BARRA_ALTURA;
        float base = Hud.RODAPE_ALTURA + (topoLivre - Hud.RODAPE_ALTURA - lado) / 2f;
        this.geometria = new MapaGeometria(mapa, MAPA_X, base, CELULA);
        this.desenhista = new DesenhistaDoMundo(missao, geometria, posicoes, jogo.getRecursos());
        this.hud = new Hud(partida, jogo.getRecursos(), jogo.getTocador());
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean keyDown(int tecla) {
        if (!missao.isEmAndamento()) {
            if (tecla == Keys.ENTER || tecla == Keys.NUMPAD_ENTER) {
                jogo.getTocador().tocar(Som.SELECIONAR);
                jogo.trocarTela(resumo != null ? new TelaRanking(jogo, resumo) : new TelaMenu(jogo));
                return true;
            }
            return false;
        }
        if (tecla == Keys.P) {
            jogo.trocarTelaMantendo(new TelaPausa(jogo, this));
            return true;
        }

        Acao acao = TecladoParaAcao.converter(tecla);
        if (acao == Acao.INVALIDA) {
            return false; // tecla sem ação: nada muda e nenhum turno é gasto
        }
        executar(acao);
        if (ehMovimento(acao) && missao.isEmAndamento()) {
            teclaSegurada = tecla;
            acaoSegurada = acao;
            repeticao.iniciar();
        }
        return true;
    }

    @Override
    public boolean keyUp(int tecla) {
        if (tecla == teclaSegurada) {
            pararRepeticao();
            return true;
        }
        return false;
    }

    private static boolean ehMovimento(Acao acao) {
        return acao == Acao.CIMA || acao == Acao.BAIXO || acao == Acao.ESQUERDA || acao == Acao.DIREITA;
    }

    private void pararRepeticao() {
        repeticao.parar();
        teclaSegurada = -1;
        acaoSegurada = null;
    }

    /** Um turno completo: chama a Partida, atualiza as mensagens e reage ao que aconteceu. */
    private void executar(Acao acao) {
        int pontosAntes = missao.getPontos();
        ResultadoTurno resultado = partida.executar(acao);
        if (acao == Acao.SAIR) {
            log("missão abortada pelo piloto");
            jogo.trocarTela(new TelaMenu(jogo));
            return;
        }
        if (ehMovimento(acao)) {
            rotacaoNave = rotacaoPara(acao);
        }

        mensagens = MensagensDoTurno.de(resultado.eventos(), missao);
        reagir(resultado, missao.getPontos() - pontosAntes);
        log(acao + " -> " + resultado.ocorrencias() + " movimentos=" + missao.getMovimentos()
                + " pontos=" + missao.getPontos() + " vidas=" + missao.getNave().getVidas()
                + " status=" + missao.getStatus());

        if (missao.getStatus() == StatusMissao.CUMPRIDA) {
            resumo = partida.concluir();
            log("vitória registrada no ranking: entrouNoTop=" + resumo.resultadoRanking().entrouNoTop()
                    + " tempo=" + resumo.tempoSegundos() + "s");
        }
        if (!missao.isEmAndamento()) {
            pararRepeticao();
        }
    }

    /** Graus no sentido anti-horário do libGDX; o sprite da nave aponta para cima. */
    private static float rotacaoPara(Acao acao) {
        switch (acao) {
            case DIREITA: return -90f;
            case BAIXO: return 180f;
            case ESQUERDA: return 90f;
            default: return 0f;
        }
    }

    /** Som e efeito de cada ocorrência. Só apresenta: a regra já foi decidida pela Partida. */
    private void reagir(ResultadoTurno resultado, int variacaoPontos) {
        TocadorDeSom som = jogo.getTocador();
        Posicao nave = missao.getNave().getPosicao();
        Posicao plataforma = missao.getMapa().getPlataforma();
        for (OcorrenciaTurno ocorrencia : resultado.ocorrencias()) {
            switch (ocorrencia) {
                case MOVIMENTO:
                    som.tocar(Som.MOVER);
                    break;
                case EMBARQUE:
                    efeitos.adicionar(new EfeitoAnimado(Imagem.BRILHO, nave.x(), nave.y()));
                    som.tocar(Som.EMBARCAR);
                    break;
                case ENTREGA:
                    efeitos.adicionar(new EfeitoAnimado(Imagem.BRILHO, plataforma.x(), plataforma.y()));
                    efeitos.adicionar(new EfeitoAnimado(Imagem.FAISCAS, plataforma.x(), plataforma.y()));
                    efeitos.adicionar(new TextoFlutuante("Entregue!", TextoFlutuante.Tom.POSITIVO,
                            plataforma.x(), plataforma.y() - 0.4f));
                    som.tocar(Som.ENTREGAR);
                    break;
                case COLISAO:
                    efeitos.adicionar(new EfeitoAnimado(Imagem.EXPLOSAO, nave.x(), nave.y()));
                    efeitos.adicionar(new TextoFlutuante("-1 vida", TextoFlutuante.Tom.NEGATIVO,
                            nave.x(), nave.y() - 0.4f));
                    tremor.iniciar(9f, 0.5f);
                    flash.iniciar(0.35f);
                    piscar.iniciar(1f);
                    som.tocar(Som.COLISAO);
                    break;
                case VITORIA:
                    som.pausarMusica();
                    som.tocar(Som.VITORIA);
                    break;
                case DERROTA:
                    som.pausarMusica();
                    som.tocar(Som.DERROTA);
                    break;
            }
        }
        // O "-1" de cada passo poluiria a tela; só variações maiores aparecem (embarque).
        if (Math.abs(variacaoPontos) > 1) {
            String texto = (variacaoPontos > 0 ? "+" : "") + variacaoPontos;
            TextoFlutuante.Tom tom = variacaoPontos > 0 ? TextoFlutuante.Tom.POSITIVO : TextoFlutuante.Tom.NEGATIVO;
            efeitos.adicionar(new TextoFlutuante(texto, tom, nave.x(), nave.y()));
        }
    }

    // ------------------------------------------------------------ ciclo de vida

    @Override
    protected void aoEsconder() {
        pararRepeticao();
    }

    @Override
    protected void atualizar(float delta) {
        tempo += delta;
        posicoes.atualizar(desenhista.objetosEmOrdem(), delta);
        efeitos.atualizar(delta);
        tremor.atualizar(delta);
        flash.atualizar(delta);
        piscar.atualizar(delta);

        if (repeticao.isAtiva() && !Gdx.input.isKeyPressed(teclaSegurada)) {
            pararRepeticao(); // a janela perdeu o foco e o keyUp não chegou
        }
        if (repeticao.atualizar(delta) && missao.isEmAndamento()) {
            executar(acaoSegurada);
        }
    }

    // ------------------------------------------------------------------ desenho

    @Override
    protected void desenharMundo(SpriteBatch batch) {
        boolean naveVisivel = !piscar.isAtivo() || ((int) (piscar.getRestante() * 12)) % 2 == 0;
        desenhista.desenhar(batch, tempo, tremor.deslocamentoX(), tremor.deslocamentoY(), rotacaoNave,
                naveVisivel, repeticao.isAtiva(), efeitos);
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        if (flash.isAtivo()) {
            formas.setColor(1f, 0.1f, 0.05f, 0.45f * flash.fracaoRestante());
            formas.rect(geometria.xTela(missao.getMapa().getMinX()), geometria.yTela(missao.getMapa().getMaxY()),
                    geometria.getLado(), geometria.getLado());
        }
        hud.desenharFormas(formas);
        if (!missao.isEmAndamento()) {
            // Caixa na parte de baixo do mapa, para não cobrir a plataforma (efeitos da entrega).
            formas.setColor(0f, 0f, 0f, 0.75f);
            formas.rect(60, 70, 410, 150);
            formas.setColor(missao.getStatus() == StatusMissao.CUMPRIDA
                    ? new Color(0.3f, 0.9f, 0.4f, 0.9f) : new Color(0.95f, 0.25f, 0.2f, 0.9f));
            formas.rect(60, 216, 410, 4);
        }
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        desenhista.desenharTextos(batch, fonte, 0f, 0f, efeitos);
        hud.desenharTextos(batch, fonte, mensagens);
        if (!missao.isEmAndamento()) {
            desenharFimDePartida(batch, fonte);
        }
    }

    private void desenharFimDePartida(SpriteBatch batch, BitmapFont fonte) {
        float centroX = 265;
        if (missao.getStatus() == StatusMissao.CUMPRIDA) {
            fonte.getData().setScale(2f);
            escreverCentralizado(batch, fonte, "MISSÃO CUMPRIDA!", centroX, 180, Color.GREEN);
            fonte.getData().setScale(1f);
            escreverCentralizado(batch, fonte, "Pontuação final: " + missao.getPontos()
                    + "   Tempo: " + partida.getDuracaoSegundos() + " s", centroX, 135, Color.WHITE);
            escreverCentralizado(batch, fonte, "Enter: ver o ranking", centroX, 100, Color.LIGHT_GRAY);
        } else {
            fonte.getData().setScale(2f);
            escreverCentralizado(batch, fonte, "GAME OVER", centroX, 180, Color.RED);
            fonte.getData().setScale(1f);
            escreverCentralizado(batch, fonte, "A missão fracassou.", centroX, 135, Color.WHITE);
            escreverCentralizado(batch, fonte, "Enter: voltar ao menu", centroX, 100, Color.LIGHT_GRAY);
        }
    }

    Partida getPartida() {
        return partida;
    }
}
