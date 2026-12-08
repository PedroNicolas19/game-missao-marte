package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.Carregamento;
import br.unifor.missaomarte.aplicacao.servidor.PartidaRegistrada;
import br.unifor.missaomarte.aplicacao.servidor.ResultadoPartida;
import br.unifor.missaomarte.gdx.toque.AreaDeToque;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;

import java.time.ZoneId;
import java.util.List;

/** Meu histórico: as últimas 10 partidas do jogador, carregadas do servidor. R recarrega. */
class TelaHistorico extends TelaBase {

    static final int QUANTIDADE = 10;
    private static final float[] COLUNAS = {50, 210, 310, 420, 520, 620};

    private final Carregamento<List<PartidaRegistrada>> carga = new Carregamento<>();
    private final ZoneId fuso = ZoneId.systemDefault();

    TelaHistorico(MissaoMarteJogo jogo) {
        super(jogo);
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
        jogo.getServidor().carregarHistorico(jogo.getSessao(), QUANTIDADE, resposta -> {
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
        painel(formas, 30, 60, 740, 470);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        float centro = MissaoMarteJogo.LARGURA / 2f;
        escreverTitulo(batch, fonte, "MEU HISTÓRICO", 550);
        String nome = jogo.isLogado() ? jogo.getSessao().nome() : "";
        escreverCentralizado(batch, fonte, "Últimas " + QUANTIDADE + " partidas de " + nome,
                centro, 505, Color.LIGHT_GRAY);

        float y = 470;
        if (carga.isCarregando()) {
            escreverCentralizado(batch, fonte, "Carregando o histórico...", centro, 300, Color.LIGHT_GRAY);
        } else if (carga.isErro()) {
            escreverCentralizado(batch, fonte, carga.getMensagem(), centro, 300, Color.RED);
            escreverCentralizado(batch, fonte, carga.isNaoAutorizado()
                    ? "Você voltou ao modo convidado." : dica("R: tentar de novo", "Toque em Tentar de novo"), centro, 270, Color.LIGHT_GRAY);
        } else {
            desenharTabela(batch, fonte, carga.getValor(), y);
        }
        if (!jogo.isToque()) { // no toque, os botões do rodapé já dizem o que fazer
            escreverCentralizado(batch, fonte, "Enter ou Esc: voltar ao menu", centro, 40, Color.LIGHT_GRAY);
        }
    }

    private void desenharTabela(SpriteBatch batch, BitmapFont fonte, List<PartidaRegistrada> partidas, float y) {
        String[] cabecalho = {"Data e hora", "Resultado", "Dificuldade", "Pontos", "Tempo", "Movimentos"};
        for (int i = 0; i < cabecalho.length; i++) {
            escrever(batch, fonte, cabecalho[i], COLUNAS[i], y, Color.LIGHT_GRAY);
        }
        if (partidas.isEmpty()) {
            escrever(batch, fonte, "Nenhuma partida enviada ainda. Jogue uma missão!", COLUNAS[0], y - 34, Color.GRAY);
            return;
        }
        for (int i = 0; i < partidas.size(); i++) {
            PartidaRegistrada p = partidas.get(i);
            float linha = y - 34 - 32 * i;
            Color cor = p.resultado() == ResultadoPartida.VITORIA ? Color.WHITE : new Color(1f, 0.6f, 0.6f, 1f);
            escrever(batch, fonte, FormatoDoServidor.dataHora(p.dataHora(), fuso), COLUNAS[0], linha, cor);
            escrever(batch, fonte, FormatoDoServidor.resultado(p.resultado()), COLUNAS[1], linha, cor);
            escrever(batch, fonte, p.dificuldade().toString(), COLUNAS[2], linha, cor);
            escrever(batch, fonte, String.valueOf(p.pontuacao()), COLUNAS[3], linha, cor);
            escrever(batch, fonte, FormatoDoServidor.tempo(p.duracaoSegundos()), COLUNAS[4], linha, cor);
            escrever(batch, fonte, String.valueOf(p.movimentos()), COLUNAS[5], linha, cor);
        }
    }
}
