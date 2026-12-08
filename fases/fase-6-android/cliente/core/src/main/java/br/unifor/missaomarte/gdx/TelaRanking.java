package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.ResultadoRegistro;
import br.unifor.missaomarte.aplicacao.ResumoPartida;
import br.unifor.missaomarte.dominio.Ranking;
import br.unifor.missaomarte.dominio.RegistroRanking;
import br.unifor.missaomarte.gdx.toque.AreaDeToque;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;

import java.util.List;

/** Ranking local (modo convidado): Top 5 e, depois de uma vitória, o resumo da partida. Enter ou Esc voltam ao menu. */
class TelaRanking extends TelaBase {

    private static final float[] COLUNAS = {60, 100, 290, 380, 480, 570};

    private final Ranking ranking;
    /** null quando a tela é aberta pelo menu (sem partida recém-terminada). */
    private final ResumoPartida resumo;

    TelaRanking(MissaoMarteJogo jogo, ResumoPartida resumo) {
        super(jogo);
        this.resumo = resumo;
        this.ranking = jogo.getServicoRanking().consultar();
    }

    @Override
    public boolean keyDown(int tecla) {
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
        return areas;
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        painel(formas, 40, 60, 720, 470);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        escreverTitulo(batch, fonte, "RANKING LOCAL TOP " + Ranking.LIMITE, 550);

        float y = resumo == null ? 470 : 500;
        String[] cabecalho = {"#", "Piloto", "Pontos", "Dificuldade", "Resgates", "Data"};
        for (int i = 0; i < cabecalho.length; i++) {
            escrever(batch, fonte, cabecalho[i], COLUNAS[i], y, Color.LIGHT_GRAY);
        }

        List<RegistroRanking> registros = ranking.getRegistros();
        if (registros.isEmpty()) {
            escrever(batch, fonte, "Nenhuma missão registrada ainda.", COLUNAS[1], y - 30, Color.GRAY);
        }
        for (int i = 0; i < registros.size(); i++) {
            RegistroRanking r = registros.get(i);
            float linha = y - 30 * (i + 1);
            Color cor = i == 0 ? Color.GOLD : Color.WHITE;
            escrever(batch, fonte, (i + 1) + ".", COLUNAS[0], linha, cor);
            escrever(batch, fonte, r.nome(), COLUNAS[1], linha, cor);
            escrever(batch, fonte, String.valueOf(r.pontuacao()), COLUNAS[2], linha, cor);
            escrever(batch, fonte, r.dificuldade().toString(), COLUNAS[3], linha, cor);
            escrever(batch, fonte, String.valueOf(r.passageirosResgatados()), COLUNAS[4], linha, cor);
            escrever(batch, fonte, r.dataHora(), COLUNAS[5], linha, cor);
        }

        if (resumo != null) {
            desenharResumo(batch, fonte);
        }
        if (!jogo.isToque()) { // no toque, o botão do rodapé já diz o que fazer
            escreverCentralizado(batch, fonte, "Enter ou Esc: voltar ao menu", MissaoMarteJogo.LARGURA / 2f, 40,
                    Color.LIGHT_GRAY);
        }
    }

    /** Mesmas informações que o console mostrava ao cumprir a missão. */
    private void desenharResumo(SpriteBatch batch, BitmapFont fonte) {
        float x = 60;
        float y = 290;
        escrever(batch, fonte, "Missão cumprida! Estatísticas da partida:", x, y, Color.GREEN);
        String[] linhas = {
                "Pontuação final: " + resumo.pontuacao() + " pontos",
                "Movimentos: " + resumo.movimentos(),
                "Tempo de jogo: " + resumo.tempoSegundos() + " segundos",
                "Passageiros resgatados: " + resumo.passageirosResgatados()
        };
        for (String linha : linhas) {
            y -= 24;
            escrever(batch, fonte, linha, x + 10, y, Color.WHITE);
        }

        y -= 34;
        RegistroRanking recorde = resumo.recordeAnterior();
        int pontosRecorde = recorde == null ? 0 : recorde.pontuacao();
        if (resumo.pontuacao() > pontosRecorde && pontosRecorde > 0) {
            escrever(batch, fonte, "Novo recorde absoluto do sistema!", x, y, Color.GOLD);
        } else if (pontosRecorde > 0) {
            escrever(batch, fonte, "Recorde a ser batido: " + pontosRecorde + " pontos (" + recorde.nome() + ")",
                    x, y, Color.LIGHT_GRAY);
        }

        ResultadoRegistro resultado = resumo.resultadoRanking();
        y -= 26;
        if (resultado.entrouNoTop()) {
            escrever(batch, fonte, "Parabéns! Você entrou para o Top " + Ranking.LIMITE + "!", x, y, Color.YELLOW);
        } else {
            escrever(batch, fonte, "A pontuação não alcançou o Top " + Ranking.LIMITE + ".", x, y, Color.LIGHT_GRAY);
        }
        if (resultado.erroAoSalvar() != null) {
            y -= 26;
            escrever(batch, fonte, "Não foi possível salvar o ranking: " + resultado.erroAoSalvar(), x, y, Color.RED);
        }
    }
}
