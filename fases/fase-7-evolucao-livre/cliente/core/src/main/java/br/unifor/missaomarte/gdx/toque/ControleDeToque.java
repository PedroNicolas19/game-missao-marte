package br.unifor.missaomarte.gdx.toque;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Layout e estado dos botões virtuais da partida, sem libGDX.
 *
 * <p><b>Layout.</b> No modo toque o jogo usa um ExtendViewport de 800 x 600: em
 * telas mais largas que 4:3, o mundo ganha uma faixa extra à direita do x = 800,
 * e os botões vão para lá, sem cobrir o mapa nem o painel. Se a faixa for
 * estreita demais (telas 4:3 ou quase), os botões ficam por cima da parte de
 * baixo do painel lateral, semitransparentes.
 *
 * <p><b>Dedos.</b> Cada toque tem um identificador de ponteiro. O controle
 * lembra qual botão cada ponteiro apertou, então soltar um dedo só solta o botão
 * daquele dedo (dá para segurar uma seta e tocar em Embarcar com outro).
 */
public final class ControleDeToque {

    /** Largura do mundo fixo do jogo; a área extra começa aqui. */
    public static final float LARGURA_BASE = 800f;
    public static final float ALTURA_MUNDO = 600f;
    /** Abaixo disso a faixa extra não comporta os botões. */
    public static final float LARGURA_MINIMA_DA_FAIXA = 150f;
    /** Área de reserva em telas 4:3: parte de baixo do painel lateral do HUD. */
    static final Retangulo AREA_SOBREPOSTA = new Retangulo(548f, 34f, 246f, 300f);

    private static final float MARGEM = 10f;
    private static final float ESPACO = 8f;
    private static final float LADO_MAXIMO = 110f;

    private final Map<BotaoVirtual, Retangulo> retangulos = new EnumMap<>(BotaoVirtual.class);
    private final Map<Integer, BotaoVirtual> porPonteiro = new HashMap<>();
    private Retangulo area = AREA_SOBREPOSTA;
    private boolean naFaixaExtra;

    public ControleDeToque() {
        organizar(LARGURA_BASE);
    }

    /**
     * Recalcula a posição dos botões para a largura atual do mundo (no
     * ExtendViewport, worldWidth; 800 em telas 4:3).
     */
    public void organizar(float larguraDoMundo) {
        float faixa = larguraDoMundo - LARGURA_BASE;
        naFaixaExtra = faixa >= LARGURA_MINIMA_DA_FAIXA;
        area = naFaixaExtra ? new Retangulo(LARGURA_BASE, 0f, faixa, ALTURA_MUNDO) : AREA_SOBREPOSTA;
        retangulos.clear();

        float larguraUtil = area.largura() - 2 * MARGEM;
        float alturaUtil = area.altura() - 2 * MARGEM;
        // A cruz das setas ocupa 3 x 3 casas; as três ações ficam em coluna acima dela.
        float lado = Math.min(LADO_MAXIMO, Math.min(larguraUtil / 3f, alturaUtil * 0.55f / 3f));
        float alturaAcao = Math.min(56f, (alturaUtil - 3 * lado - 3 * ESPACO) / 3f);
        float larguraAcao = Math.min(larguraUtil, 3 * lado);

        float cruzX = area.centroX() - 1.5f * lado;
        float cruzY = area.y() + MARGEM;
        retangulos.put(BotaoVirtual.ESQUERDA, new Retangulo(cruzX, cruzY + lado, lado, lado));
        retangulos.put(BotaoVirtual.DIREITA, new Retangulo(cruzX + 2 * lado, cruzY + lado, lado, lado));
        retangulos.put(BotaoVirtual.BAIXO, new Retangulo(cruzX + lado, cruzY, lado, lado));
        retangulos.put(BotaoVirtual.CIMA, new Retangulo(cruzX + lado, cruzY + 2 * lado, lado, lado));

        float acaoX = area.centroX() - larguraAcao / 2f;
        float y = cruzY + 3 * lado + ESPACO;
        for (BotaoVirtual botao : new BotaoVirtual[] {BotaoVirtual.ABORTAR, BotaoVirtual.SOM, BotaoVirtual.EMBARCAR}) {
            retangulos.put(botao, new Retangulo(acaoX, y, larguraAcao, alturaAcao));
            y += alturaAcao + ESPACO;
        }
    }

    /** @return o botão nesse ponto do mundo, ou null */
    public BotaoVirtual botaoEm(float x, float y) {
        for (Map.Entry<BotaoVirtual, Retangulo> item : retangulos.entrySet()) {
            if (item.getValue().contem(x, y)) {
                return item.getKey();
            }
        }
        return null;
    }

    /** Dedo apoiado. @return o botão tocado (e agora segurado por esse ponteiro), ou null */
    public BotaoVirtual tocar(int ponteiro, float x, float y) {
        BotaoVirtual botao = botaoEm(x, y);
        if (botao != null) {
            porPonteiro.put(ponteiro, botao);
        }
        return botao;
    }

    /** Dedo levantado (ou arrastado para fora do botão). @return o botão que ele segurava, ou null */
    public BotaoVirtual soltar(int ponteiro) {
        return porPonteiro.remove(ponteiro);
    }

    public void soltarTodos() {
        porPonteiro.clear();
    }

    /** @return o botão segurado por esse ponteiro, ou null */
    public BotaoVirtual seguradoPor(int ponteiro) {
        return porPonteiro.get(ponteiro);
    }

    public boolean isSegurado(BotaoVirtual botao) {
        return porPonteiro.containsValue(botao);
    }

    public Retangulo retanguloDe(BotaoVirtual botao) {
        return retangulos.get(botao);
    }

    public Map<BotaoVirtual, Retangulo> getRetangulos() {
        return Collections.unmodifiableMap(retangulos);
    }

    /** A área onde os botões foram colocados. */
    public Retangulo getArea() {
        return area;
    }

    /** false em telas sem faixa extra: os botões estão por cima do painel. */
    public boolean isNaFaixaExtra() {
        return naFaixaExtra;
    }
}
