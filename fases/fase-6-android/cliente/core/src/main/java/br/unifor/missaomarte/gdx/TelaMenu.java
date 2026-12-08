package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.FalhaNoRankingException;
import br.unifor.missaomarte.gdx.toque.AreaDeToque;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu principal. As opções dependem do modo:
 * <ul>
 *   <li>convidado: 1 Jogar, 2 Ranking local, 3 Limpar ranking local, 4 Entrar ou criar conta, 5 Sair;</li>
 *   <li>logado: 1 Jogar, 2 Ranking global, 3 Meu histórico, 4 Sair da conta, 5 Sair.</li>
 * </ul>
 * Nos dois modos, 6 abre a configuração do servidor (Fase 6). O 5 continua
 * sendo "Sair", como na Fase 5. No modo toque, cada linha é tocável e leva à
 * mesma tecla do número.
 * Mostra a nave animada sobre o fundo, toca o som de seleção e retoma a música
 * pausada no fim da última partida.
 */
class TelaMenu extends TelaBase {

    private static final String[] OPCOES_CONVIDADO = {
            "1. Iniciar nova missão",
            "2. Ver ranking local (Top 5)",
            "3. Limpar ranking local",
            "4. Entrar ou criar conta",
            "5. Sair do jogo",
            "6. Configurar servidor"
    };

    private static final String[] OPCOES_LOGADO = {
            "1. Iniciar nova missão",
            "2. Ver ranking global (Top 10)",
            "3. Meu histórico",
            "4. Sair da conta",
            "5. Sair do jogo",
            "6. Configurar servidor"
    };

    private static final float PRIMEIRA_LINHA = 375f;
    private static final float ALTURA_LINHA = 32f;

    /** Resultado da última opção que não troca de tela, ou um aviso do jogo (sessão expirada). */
    private String aviso = "";

    private float tempo;

    TelaMenu(MissaoMarteJogo jogo) {
        super(jogo);
    }

    @Override
    protected void aoMostrar() {
        jogo.getTocador().retomarMusica();
        String pendente = jogo.retirarAviso();
        if (pendente != null) {
            aviso = pendente;
        }
    }

    @Override
    public boolean keyDown(int tecla) {
        int opcao = opcaoDa(tecla);
        if (tecla == Keys.ESCAPE) {
            opcao = 5;
        }
        if (opcao == 0) {
            return false;
        }
        if (opcao == 5) {
            Gdx.app.exit();
            return true;
        }
        jogo.getTocador().tocar(Som.SELECIONAR);
        if (opcao == 1) {
            jogo.trocarTela(new TelaNovaPartida(jogo));
        } else if (opcao == 6) {
            jogo.trocarTela(new TelaServidor(jogo, false));
        } else if (jogo.isLogado()) {
            opcaoLogado(opcao);
        } else {
            opcaoConvidado(opcao);
        }
        return true;
    }

    private void opcaoConvidado(int opcao) {
        switch (opcao) {
            case 2:
                jogo.trocarTela(new TelaRanking(jogo, null));
                break;
            case 3:
                limparRanking();
                break;
            case 4:
                jogo.trocarTela(new TelaConta(jogo));
                break;
            default:
                break;
        }
    }

    private void opcaoLogado(int opcao) {
        switch (opcao) {
            case 2:
                jogo.trocarTela(new TelaRankingGlobal(jogo, null));
                break;
            case 3:
                jogo.trocarTela(new TelaHistorico(jogo));
                break;
            case 4:
                jogo.sairDaConta();
                aviso = "Você saiu da conta. Modo convidado.";
                break;
            default:
                break;
        }
    }

    private static int opcaoDa(int tecla) {
        if (tecla >= Keys.NUM_1 && tecla <= Keys.NUM_6) {
            return tecla - Keys.NUM_1 + 1;
        }
        if (tecla >= Keys.NUMPAD_1 && tecla <= Keys.NUMPAD_6) {
            return tecla - Keys.NUMPAD_1 + 1;
        }
        return 0;
    }

    private void limparRanking() {
        try {
            jogo.getServicoRanking().limpar();
            aviso = "Ranking local apagado.";
        } catch (FalhaNoRankingException e) {
            aviso = "Não foi possível apagar o ranking: " + e.getMessage();
        }
    }

    /** Uma linha tocável por opção (tecla 1 a 6) e o botão do som (tecla M). */
    @Override
    protected List<AreaDeToque> areasDeToque() {
        List<AreaDeToque> areas = new ArrayList<>();
        for (int i = 0; i < OPCOES_CONVIDADO.length; i++) {
            float topo = PRIMEIRA_LINHA - i * ALTURA_LINHA;
            areas.add(AreaDeToque.linha(266, topo - 25, 308, ALTURA_LINHA - 2, Keys.NUM_1 + i));
        }
        areas.add(botaoDoRodape(0, Keys.M, "Som"));
        return areas;
    }

    @Override
    protected void atualizar(float delta) {
        tempo += delta;
    }

    /** Nave flutuando, com o propulsor animado embaixo. */
    @Override
    protected void desenharMundo(SpriteBatch batch) {
        Recursos recursos = jogo.getRecursos();
        float lado = 110f;
        float x = 95f;
        float y = 250f + MathUtils.sin(tempo * 2.2f) * 10f;
        TextureRegion chama = recursos.quadroEmLaco(Imagem.PROPULSOR, tempo);
        batch.draw(chama, x + lado / 2f - 14f, y - 40f, 28f, 56f);
        batch.draw(recursos.regiao(Imagem.NAVE), x, y, lado, lado);
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        painel(formas, 260, 180, 320, 208);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        float centro = MissaoMarteJogo.LARGURA / 2f;
        escreverTitulo(batch, fonte, "MISSÃO MARTE UNIFOR", 480);
        escreverCentralizado(batch, fonte, "Pilote sua nave, salve os passageiros e desvie dos perigos!",
                centro, 430, Color.LIGHT_GRAY);

        String modo = jogo.isLogado()
                ? "Piloto: " + jogo.getSessao().nome() + " (conectado ao ranking global)"
                : "Modo convidado (ranking local)";
        escreverCentralizado(batch, fonte, modo, centro, 405, jogo.isLogado() ? Color.GREEN : Color.GRAY);

        float y = PRIMEIRA_LINHA;
        for (String opcao : jogo.isLogado() ? OPCOES_LOGADO : OPCOES_CONVIDADO) {
            escrever(batch, fonte, opcao, 290, y, Color.WHITE);
            y -= ALTURA_LINHA;
        }
        escreverCentralizado(batch, fonte, aviso, centro, 140, Color.YELLOW);
        escreverCentralizado(batch, fonte, "Servidor: " + jogo.getServidorEmUso(), centro, 112, Color.GRAY);
        String som = " o som (" + jogo.getTocador().descricao() + ")";
        escreverCentralizado(batch, fonte, dica("Tecle o número da opção   |   M: liga/desliga" + som,
                "Toque na opção   |   botão Som: liga/desliga" + som), centro, 80, Color.LIGHT_GRAY);
    }
}
