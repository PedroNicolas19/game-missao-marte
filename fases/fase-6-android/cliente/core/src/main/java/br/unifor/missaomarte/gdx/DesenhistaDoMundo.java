package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.ObjetoRenderizavel;
import br.unifor.missaomarte.dominio.PlataformaDePouso;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Desenha o mapa da partida com sprites: terreno em todas as casas e, por cima,
 * plataforma, asteroides, passageiros, inimigos e a nave por último, mais os
 * efeitos e os textos flutuantes. Só lê a Missao; não decide nada.
 *
 * A imagem de cada objeto vem do símbolo (ImagemDoSimbolo), e a posição de
 * desenho vem das PosicoesVisuais, que deslizam entre as casas.
 */
final class DesenhistaDoMundo {

    private static final Color VERDE = new Color(0.55f, 1f, 0.55f, 1f);
    private static final Color VERMELHO = new Color(1f, 0.4f, 0.35f, 1f);

    private final Missao missao;
    private final PlataformaDePouso plataforma;
    private final MapaGeometria geometria;
    private final PosicoesVisuais posicoes;
    private final Recursos recursos;
    private final Escritor escritor = new Escritor();

    DesenhistaDoMundo(Missao missao, MapaGeometria geometria, PosicoesVisuais posicoes, Recursos recursos) {
        this.missao = missao;
        this.plataforma = PlataformaDePouso.de(missao.getMapa());
        this.geometria = geometria;
        this.posicoes = posicoes;
        this.recursos = recursos;
    }

    /** Objetos na ordem de desenho: quem vem depois cobre quem veio antes. */
    List<ObjetoRenderizavel> objetosEmOrdem() {
        List<ObjetoRenderizavel> objetos = new ArrayList<>();
        objetos.add(plataforma);
        objetos.addAll(missao.getAsteroides());
        objetos.addAll(missao.getPassageiros());
        objetos.addAll(missao.getInimigos());
        objetos.add(missao.getNave());
        return objetos;
    }

    /**
     * @param tempo          segundos desde o início da tela (animações em laço)
     * @param dx             deslocamento do tremor, em pixels; dy idem
     * @param rotacaoNave    graus, sentido anti-horário (0 = nariz para cima)
     * @param naveVisivel    false nos instantes em que a nave pisca
     * @param propulsorForte tecla de movimento segurada (desafio 4)
     */
    void desenhar(SpriteBatch batch, float tempo, float dx, float dy, float rotacaoNave,
                  boolean naveVisivel, boolean propulsorForte, Efeitos efeitos) {
        float c = geometria.getTamanhoCelula();
        Mapa mapa = missao.getMapa();
        TextureRegion terreno = recursos.regiao(Imagem.TERRENO);
        for (int y = mapa.getMinY(); y <= mapa.getMaxY(); y++) {
            for (int x = mapa.getMinX(); x <= mapa.getMaxX(); x++) {
                batch.draw(terreno, geometria.xTela(x) + dx, geometria.yTela(y) + dy, c, c);
            }
        }

        for (ObjetoRenderizavel objeto : objetosEmOrdem()) {
            float x = geometria.xTela(posicoes.x(objeto)) + dx;
            float y = geometria.yTela(posicoes.y(objeto)) + dy;
            if (objeto == missao.getNave()) {
                if (naveVisivel) {
                    desenharNave(batch, tempo, x, y, c, rotacaoNave, propulsorForte);
                }
            } else {
                Imagem imagem = ImagemDoSimbolo.de(objeto.getSimbolo());
                batch.draw(recursos.quadroEmLaco(imagem, tempo), x, y, c, c);
            }
        }

        for (EfeitoAnimado efeito : efeitos.getAnimacoes()) {
            float lado = c * 1.6f;
            float cx = geometria.centroX(efeito.getX()) + dx;
            float cy = geometria.centroY(efeito.getY()) + dy;
            batch.draw(recursos.quadro(efeito.getImagem(), efeito.quadroAtual()),
                    cx - lado / 2f, cy - lado / 2f, lado, lado);
        }
    }

    /**
     * A nave gira pela última direção e leva o propulsor animado atrás dela. Os
     * dois giram em torno do centro da casa, então o propulsor fica sempre na traseira.
     */
    private void desenharNave(SpriteBatch batch, float tempo, float x, float y, float c, float rotacao,
                              boolean forte) {
        float meio = c / 2f;
        float escalaChama = forte ? 1.5f : 1f;
        TextureRegion chama = recursos.quadroEmLaco(Imagem.PROPULSOR, forte ? tempo * 1.8f : tempo);
        float larguraChama = c * 0.28f;
        float alturaChama = c * 0.5f * escalaChama;
        // Chama abaixo da nave, com a origem do giro no centro da casa.
        float chamaX = x + meio - larguraChama / 2f;
        float chamaY = y + c * 0.12f - alturaChama;
        batch.draw(chama, chamaX, chamaY, larguraChama / 2f, meio - (chamaY - y),
                larguraChama, alturaChama, 1f, 1f, rotacao);
        batch.draw(recursos.regiao(Imagem.NAVE), x, y, meio, meio, c, c, 1f, 1f, rotacao);
    }

    /** Textos flutuantes ("+30", "-1 vida", "Entregue!"), com transparência. */
    void desenharTextos(SpriteBatch batch, BitmapFont fonte, float dx, float dy, Efeitos efeitos) {
        for (TextoFlutuante texto : efeitos.getTextos()) {
            Color base = switch (texto.getTom()) {
                case POSITIVO -> VERDE;
                case NEGATIVO -> VERMELHO;
                case NEUTRO -> Color.WHITE;
            };
            Color cor = new Color(base.r, base.g, base.b, MathUtils.clamp(texto.alfa(), 0f, 1f));
            fonte.getData().setScale(1.3f);
            escritor.escreverCentralizado(batch, fonte, texto.getTexto(), geometria.centroX(texto.getX()) + dx,
                    geometria.centroY(texto.getY()) + dy, cor);
            fonte.getData().setScale(1f);
        }
    }

    MapaGeometria getGeometria() {
        return geometria;
    }
}
