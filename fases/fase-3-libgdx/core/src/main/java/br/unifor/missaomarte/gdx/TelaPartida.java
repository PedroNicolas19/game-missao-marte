package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.Acao;
import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.aplicacao.ResumoPartida;
import br.unifor.missaomarte.dominio.Evento;
import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Nave;
import br.unifor.missaomarte.dominio.ObjetoRenderizavel;
import br.unifor.missaomarte.dominio.PlataformaDePouso;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.StatusMissao;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tela da partida. O jogo é por turnos: a tela é desenhada a cada quadro, mas o
 * estado só muda quando uma tecla vira uma Acao. Nenhuma regra fica aqui: a tela
 * converte a tecla, chama a Partida e desenha o que a Missao informa.
 */
class TelaPartida extends TelaBase {

    private static final float CELULA = 46f;
    private static final float PAINEL_X = 560f;
    private static final float PAINEL_LARGURA = 225f;
    private static final float MARGEM_OBJETO = 6f;

    private final Partida partida;
    private final Missao missao;
    private final MapaGeometria geometria;

    private List<String> mensagens = List.of("Boa missão! Resgate todos e volte à plataforma L.");
    /** Preenchido uma única vez, quando a missão é cumprida (é aí que o ranking é gravado). */
    private ResumoPartida resumo;

    TelaPartida(MissaoMarteJogo jogo, Partida partida) {
        super(jogo);
        this.partida = partida;
        this.missao = partida.getMissao();
        Mapa mapa = missao.getMapa();
        float lado = (mapa.getMaxY() - mapa.getMinY() + 1) * CELULA;
        this.geometria = new MapaGeometria(mapa, 30f, (MissaoMarteJogo.ALTURA - lado) / 2f, CELULA);
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean keyDown(int tecla) {
        if (!missao.isEmAndamento()) {
            if (tecla == Keys.ENTER || tecla == Keys.NUMPAD_ENTER) {
                jogo.trocarTela(resumo != null ? new TelaRanking(jogo, resumo) : new TelaMenu(jogo));
                return true;
            }
            return false;
        }

        Acao acao = TecladoParaAcao.converter(tecla);
        if (acao == Acao.INVALIDA) {
            return false; // tecla sem ação: nada muda e nenhum turno é gasto
        }

        List<Evento> eventos = acao.executarEm(partida);
        if (acao == Acao.SAIR) {
            log("missão abortada pelo piloto");
            jogo.trocarTela(new TelaMenu(jogo));
            return true;
        }

        mensagens = MensagensDoTurno.de(eventos, missao);
        log(acao + " -> movimentos=" + missao.getMovimentos() + " pontos=" + missao.getPontos()
                + " vidas=" + missao.getNave().getVidas() + " status=" + missao.getStatus());

        if (missao.getStatus() == StatusMissao.CUMPRIDA) {
            resumo = partida.concluir();
            log("vitória registrada no ranking: entrouNoTop=" + resumo.resultadoRanking().entrouNoTop());
        }
        return true;
    }

    // ------------------------------------------------------------------ desenho

    @Override
    protected void desenharFormas(ShapeRenderer formas) {
        Mapa mapa = missao.getMapa();
        float c = geometria.getTamanhoCelula();
        formas.setColor(EstiloDoMapa.CELULA);
        for (int y = mapa.getMinY(); y <= mapa.getMaxY(); y++) {
            for (int x = mapa.getMinX(); x <= mapa.getMaxX(); x++) {
                formas.rect(geometria.xTela(x) + 1, geometria.yTela(y) + 1, c - 2, c - 2);
            }
        }
        for (ObjetoRenderizavel objeto : objetosVisiveis()) {
            Posicao p = objeto.getPosicao();
            formas.setColor(EstiloDoMapa.cor(objeto));
            formas.rect(geometria.xTela(p.x()) + MARGEM_OBJETO, geometria.yTela(p.y()) + MARGEM_OBJETO,
                    c - 2 * MARGEM_OBJETO, c - 2 * MARGEM_OBJETO);
        }
        if (!missao.isEmAndamento()) {
            formas.setColor(Color.BLACK);
            formas.rect(70, 230, 430, 140);
        }
    }

    @Override
    protected void desenharTextos(SpriteBatch batch, BitmapFont fonte) {
        for (ObjetoRenderizavel objeto : objetosVisiveis()) {
            Posicao p = objeto.getPosicao();
            escreverCentralizado(batch, fonte, String.valueOf(objeto.getSimbolo()),
                    geometria.centroX(p.x()), geometria.centroY(p.y()), Color.BLACK);
        }
        desenharPainel(batch, fonte);
        if (!missao.isEmAndamento()) {
            desenharFimDePartida(batch, fonte);
        }
    }

    /**
     * Um objeto por casa, na ordem plataforma, asteroides, inimigos, passageiros e
     * nave. Quem vem depois cobre quem veio antes, então a nave fica sempre por cima.
     */
    private Collection<ObjetoRenderizavel> objetosVisiveis() {
        Map<Posicao, ObjetoRenderizavel> porCasa = new LinkedHashMap<>();
        List<ObjetoRenderizavel> emOrdem = new ArrayList<>();
        emOrdem.add(PlataformaDePouso.de(missao.getMapa()));
        emOrdem.addAll(missao.getAsteroides());
        emOrdem.addAll(missao.getInimigos());
        emOrdem.addAll(missao.getPassageiros());
        emOrdem.add(missao.getNave());
        for (ObjetoRenderizavel objeto : emOrdem) {
            porCasa.remove(objeto.getPosicao());
            porCasa.put(objeto.getPosicao(), objeto);
        }
        return porCasa.values();
    }

    private void desenharPainel(SpriteBatch batch, BitmapFont fonte) {
        Nave nave = missao.getNave();
        int totalPassageiros = partida.getDificuldade().getQuantidadePassageiros();
        float y = 570;
        escrever(batch, fonte, "Piloto: " + partida.getPiloto(), PAINEL_X, y, Color.ORANGE);
        String[] indicadores = {
                "Dificuldade: " + partida.getDificuldade(),
                "Vidas: " + nave.getVidas(),
                "Pontuação: " + missao.getPontos(),
                "A bordo: " + nave.getQuantidadeABordo() + "/" + nave.getCapacidade(),
                "Resgatados: " + nave.getQuantidadeABordo() + "/" + totalPassageiros,
                "Restantes no mapa: " + missao.getPassageiros().size(),
                "Movimentos: " + missao.getMovimentos()
        };
        for (String indicador : indicadores) {
            y -= 24;
            escrever(batch, fonte, indicador, PAINEL_X, y, Color.WHITE);
        }

        y -= 40;
        escrever(batch, fonte, "Último turno:", PAINEL_X, y, Color.LIGHT_GRAY);
        y -= 22;
        for (String mensagem : mensagens) {
            y -= escreverComQuebra(batch, fonte, mensagem, PAINEL_X, y, PAINEL_LARGURA, Color.YELLOW) + 8;
        }

        desenharLegenda(batch, fonte);
        escrever(batch, fonte, "WASD/setas: mover   E: embarcar   Q/Esc: sair", 30, 25, Color.GRAY);
    }

    /** Legenda montada a partir dos objetos que estão no mapa (o símbolo vem de cada um). */
    private void desenharLegenda(SpriteBatch batch, BitmapFont fonte) {
        Map<String, ObjetoRenderizavel> porNome = new LinkedHashMap<>();
        porNome.put("Nave", missao.getNave());
        missao.getPassageiros().forEach(p -> porNome.putIfAbsent(EstiloDoMapa.nome(p), p));
        missao.getAsteroides().forEach(a -> porNome.putIfAbsent(EstiloDoMapa.nome(a), a));
        missao.getInimigos().forEach(i -> porNome.putIfAbsent(EstiloDoMapa.nome(i), i));
        porNome.put("Plataforma", PlataformaDePouso.de(missao.getMapa()));

        float y = 190;
        escrever(batch, fonte, "Legenda:", PAINEL_X, y, Color.LIGHT_GRAY);
        for (Map.Entry<String, ObjetoRenderizavel> item : porNome.entrySet()) {
            y -= 20;
            escrever(batch, fonte, item.getValue().getSimbolo() + "  " + item.getKey(), PAINEL_X + 10, y,
                    EstiloDoMapa.cor(item.getValue()));
        }
    }

    private void desenharFimDePartida(SpriteBatch batch, BitmapFont fonte) {
        float centroX = 285;
        if (missao.getStatus() == StatusMissao.CUMPRIDA) {
            fonte.getData().setScale(2f);
            escreverCentralizado(batch, fonte, "MISSÃO CUMPRIDA!", centroX, 335, Color.GREEN);
            fonte.getData().setScale(1f);
            escreverCentralizado(batch, fonte, "Pontuação final: " + missao.getPontos(), centroX, 295, Color.WHITE);
            escreverCentralizado(batch, fonte, "Enter: ver o ranking", centroX, 260, Color.LIGHT_GRAY);
        } else {
            fonte.getData().setScale(2f);
            escreverCentralizado(batch, fonte, "GAME OVER", centroX, 335, Color.RED);
            fonte.getData().setScale(1f);
            escreverCentralizado(batch, fonte, "A missão fracassou.", centroX, 295, Color.WHITE);
            escreverCentralizado(batch, fonte, "Enter: voltar ao menu", centroX, 260, Color.LIGHT_GRAY);
        }
    }
}
