package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.Carregamento;
import br.unifor.missaomarte.aplicacao.servidor.LinhaRankingGlobal;
import br.unifor.missaomarte.aplicacao.servidor.PartidaRegistrada;
import br.unifor.missaomarte.gdx.toque.AreaDeToque;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;

import java.util.List;

/**
 * Top 10 global, carregado do servidor (assíncrono: mostra "Carregando" até a
 * resposta chegar). Depois de uma vitória, mostra a partida e se o jogador está
 * no Top 10. R recarrega depois de um erro.
 */
class TelaRankingGlobal extends TelaBase {

    private static final float[] COLUNAS = {60, 100, 300, 400, 520, 620};

    private final Carregamento<List<LinhaRankingGlobal>> carga = new Carregamento<>();
    /** Vitória recém-enviada, ou null quando a tela é aberta pelo menu. */
    private final PartidaRegistrada vitoria;

    TelaRankingGlobal(MissaoMarteJogo jogo, PartidaRegistrada vitoria) {
        super(jogo);
        this.vitoria = vitoria;
    }

    @Override
    protected void aoMostrar() {
        carregar();
    }

    private void carregar() {
        if (!jogo.isLogado()) {
            return;
        }
        carga.iniciar();
        jogo.getServidor().carregarRanking(jogo.getSessao(), resposta -> {
            carga.receber(resposta);
            if (carga.isNaoAutorizado()) {
                jogo.sessaoExpirada();
            }
        });
    }

    @Override
    public boolean keyDown(int tecla) {
        if (tecla == Keys.R && carga.isErro() && jogo.isLogado()) {
            carregar();
            return true;
        }
        if (tecla == Keys.ENTER || tecla == Keys.NUMPAD_ENTER || tecla == Keys.ESCAPE) {
            jogo.getTocador().tocar(Som.SELECIONAR);
            jogo.trocarTela(new TelaMenu(jogo));
            return true;
        }
        return false;
    }

    @Override
    protected List<AreaDeToque> areasDeToque() {
        List<AreaDeToque> areas = new ArrayList<>();
        areas.add(botaoDoRodape(0, Keys.ESCAPE, "Voltar ao menu"));
        if (carga.isErro() && jogo.isLogado()) {
            areas.add(botaoDoRodape(1, Keys.R, "Tentar de novo"));
        }
        return areas;
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        painel(formas, 40, 60, 720, 480);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        float centro = MissaoMarteJogo.LARGURA / 2f;
        escreverTitulo(batch, fonte, "RANKING GLOBAL TOP 10", 560);

        if (carga.isCarregando()) {
            escreverCentralizado(batch, fonte, "Carregando o ranking do servidor...", centro, 300, Color.LIGHT_GRAY);
        } else if (carga.isErro()) {
            escreverCentralizado(batch, fonte, carga.getMensagem(), centro, 300, Color.RED);
            escreverCentralizado(batch, fonte, carga.isNaoAutorizado()
                    ? "Você voltou ao modo convidado." : dica("R: tentar de novo", "Toque em Tentar de novo"), centro, 270, Color.LIGHT_GRAY);
        } else {
            desenharTabela(batch, fonte, carga.getValor());
        }
        if (!jogo.isToque()) { // no toque, os botões do rodapé já dizem o que fazer
            escreverCentralizado(batch, fonte, "Enter ou Esc: voltar ao menu", centro, 40, Color.LIGHT_GRAY);
        }
    }

    private void desenharTabela(SpriteBatch batch, BitmapFont fonte, List<LinhaRankingGlobal> linhas) {
        float y = vitoria == null ? 500 : 510;
        String[] cabecalho = {"#", "Piloto", "Pontos", "Dificuldade", "Tempo", "Movimentos"};
        for (int i = 0; i < cabecalho.length; i++) {
            escrever(batch, fonte, cabecalho[i], COLUNAS[i], y, Color.LIGHT_GRAY);
        }
        String meuNome = jogo.isLogado() ? jogo.getSessao().nome() : null;
        LinhaRankingGlobal minha = null;
        if (linhas.isEmpty()) {
            escrever(batch, fonte, "Nenhuma vitória registrada ainda.", COLUNAS[1], y - 28, Color.GRAY);
        }
        for (int i = 0; i < linhas.size(); i++) {
            LinhaRankingGlobal l = linhas.get(i);
            boolean eu = l.nome().equalsIgnoreCase(meuNome);
            if (eu) {
                minha = l;
            }
            float linha = y - 28 * (i + 1);
            Color cor = eu ? Color.GREEN : (i == 0 ? Color.GOLD : Color.WHITE);
            escrever(batch, fonte, l.posicao() + ".", COLUNAS[0], linha, cor);
            escrever(batch, fonte, l.nome(), COLUNAS[1], linha, cor);
            escrever(batch, fonte, String.valueOf(l.pontuacao()), COLUNAS[2], linha, cor);
            escrever(batch, fonte, l.dificuldade().toString(), COLUNAS[3], linha, cor);
            escrever(batch, fonte, FormatoDoServidor.tempo(l.duracaoSegundos()), COLUNAS[4], linha, cor);
            escrever(batch, fonte, String.valueOf(l.movimentos()), COLUNAS[5], linha, cor);
        }

        float base = 165;
        if (vitoria != null) {
            escrever(batch, fonte, "Missão cumprida! Sua partida: " + vitoria.pontuacao() + " pontos, "
                    + FormatoDoServidor.tempo(vitoria.duracaoSegundos()) + ", " + vitoria.movimentos()
                    + " movimentos.", 60, base, Color.WHITE);
        }
        if (meuNome != null) {
            if (minha != null) {
                escrever(batch, fonte, "Você está no Top 10, na posição " + minha.posicao() + " (sua melhor vitória: "
                        + minha.pontuacao() + " pontos).", 60, base - 26, Color.YELLOW);
            } else {
                escrever(batch, fonte, "Você ainda não está no Top 10.", 60, base - 26, Color.LIGHT_GRAY);
            }
        }
    }
}
