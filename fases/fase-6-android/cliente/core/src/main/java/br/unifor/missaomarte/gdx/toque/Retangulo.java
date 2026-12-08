package br.unifor.missaomarte.gdx.toque;

/**
 * Retângulo em coordenadas do mundo (origem embaixo à esquerda, como no
 * libGDX). Sem libGDX, para o layout dos botões ser testado sem janela.
 */
public record Retangulo(float x, float y, float largura, float altura) {

    public Retangulo {
        if (largura < 0 || altura < 0) {
            throw new IllegalArgumentException("largura e altura não podem ser negativas");
        }
    }

    /** O ponto está dentro, incluindo as bordas. */
    public boolean contem(float px, float py) {
        return px >= x && px <= x + largura && py >= y && py <= y + altura;
    }

    /** As áreas se cruzam. Encostar só na borda não conta como sobreposição. */
    public boolean sobrepoe(Retangulo outro) {
        return x < outro.x + outro.largura && outro.x < x + largura
                && y < outro.y + outro.altura && outro.y < y + altura;
    }

    /** Este retângulo cabe inteiro dentro do outro. */
    public boolean dentroDe(Retangulo outro) {
        return x >= outro.x && y >= outro.y
                && x + largura <= outro.x + outro.largura
                && y + altura <= outro.y + outro.altura;
    }

    public float centroX() {
        return x + largura / 2f;
    }

    public float centroY() {
        return y + altura / 2f;
    }
}
