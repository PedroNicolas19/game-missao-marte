package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Mapa;

/**
 * Converte uma casa do mapa (x, y) em coordenadas da tela, em pixels do mundo de 800 x 600.
 *
 * No jogo o eixo y cresce para baixo (CIMA é y - 1, como no console). No libGDX
 * o y cresce para cima. A inversão fica só aqui, numa classe sem libGDX, para
 * poder ser testada sem abrir janela.
 */
final class MapaGeometria {

    private final Mapa mapa;
    private final float esquerda;
    private final float base;
    private final float tamanhoCelula;

    /**
     * @param esquerda      x da borda esquerda do mapa na tela
     * @param base          y da borda de baixo do mapa na tela
     * @param tamanhoCelula lado de cada casa, em pixels
     */
    MapaGeometria(Mapa mapa, float esquerda, float base, float tamanhoCelula) {
        this.mapa = mapa;
        this.esquerda = esquerda;
        this.base = base;
        this.tamanhoCelula = tamanhoCelula;
    }

    /** x do canto inferior esquerdo da casa. */
    float xTela(int x) {
        return esquerda + (x - mapa.getMinX()) * tamanhoCelula;
    }

    /** y do canto inferior esquerdo da casa. A linha de menor y do jogo fica no topo. */
    float yTela(int y) {
        return base + (mapa.getMaxY() - y) * tamanhoCelula;
    }

    float centroX(int x) {
        return xTela(x) + tamanhoCelula / 2f;
    }

    float centroY(int y) {
        return yTela(y) + tamanhoCelula / 2f;
    }

    /**
     * Versões com fração de casa, para o desenho que desliza entre duas casas
     * (PosicoesVisuais) e para os efeitos. A inversão do eixo y é a mesma.
     */
    float xTela(float x) {
        return esquerda + (x - mapa.getMinX()) * tamanhoCelula;
    }

    float yTela(float y) {
        return base + (mapa.getMaxY() - y) * tamanhoCelula;
    }

    float centroX(float x) {
        return xTela(x) + tamanhoCelula / 2f;
    }

    float centroY(float y) {
        return yTela(y) + tamanhoCelula / 2f;
    }

    float getTamanhoCelula() {
        return tamanhoCelula;
    }

    /** Largura (e altura) do mapa inteiro na tela. */
    float getLado() {
        return (mapa.getMaxX() - mapa.getMinX() + 1) * tamanhoCelula;
    }
}
