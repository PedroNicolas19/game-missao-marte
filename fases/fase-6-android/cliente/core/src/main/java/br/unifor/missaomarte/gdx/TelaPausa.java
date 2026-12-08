package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.gdx.toque.AreaDeToque;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;
import java.util.List;

/**
 * Pausa (desafio opcional 3). A TelaPartida não é descartada: o jogo troca para
 * esta tela mantendo a partida, e P, Enter ou Esc voltam para a mesma instância,
 * com o estado intacto. Nenhum turno acontece aqui.
 */
class TelaPausa extends TelaBase {

    private final TelaPartida telaPartida;

    TelaPausa(MissaoMarteJogo jogo, TelaPartida telaPartida) {
        super(jogo);
        this.telaPartida = telaPartida;
    }

    @Override
    public boolean keyDown(int tecla) {
        if (tecla == Keys.P || tecla == Keys.ENTER || tecla == Keys.NUMPAD_ENTER || tecla == Keys.ESCAPE) {
            jogo.getTocador().tocar(Som.SELECIONAR);
            jogo.trocarTela(telaPartida);
            return true;
        }
        return false;
    }

    @Override
    protected List<AreaDeToque> areasDeToque() {
        List<AreaDeToque> areas = new ArrayList<>();
        areas.add(AreaDeToque.botao(325, 150, 150, 44, Keys.ENTER, "Continuar"));
        return areas;
    }

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        painel(formas, 200, 200, 400, 220);
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        Partida partida = telaPartida.getPartida();
        Missao missao = partida.getMissao();
        float centro = MissaoMarteJogo.LARGURA / 2f;
        escreverTitulo(batch, fonte, "PAUSA", 380);
        escreverCentralizado(batch, fonte, "Piloto: " + partida.getPiloto() + "   Pontuação: " + missao.getPontos(),
                centro, 320, Color.WHITE);
        escreverCentralizado(batch, fonte, "A bordo: " + missao.getNave().getQuantidadeABordo()
                + "   Vidas: " + missao.getNave().getVidas(), centro, 292, Color.WHITE);
        escreverCentralizado(batch, fonte, dica("P, Enter ou Esc: voltar à partida", "Toque em Continuar para voltar à partida"), centro, 240, Color.LIGHT_GRAY);
    }
}
