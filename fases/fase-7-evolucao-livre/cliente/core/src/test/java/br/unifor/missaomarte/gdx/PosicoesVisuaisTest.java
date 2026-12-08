package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.ObjetoRenderizavel;
import br.unifor.missaomarte.dominio.PlataformaDePouso;
import br.unifor.missaomarte.dominio.Posicao;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Velocidade de 12 casas por segundo: 0,05 s andam 0,6 casa. */
class PosicoesVisuaisTest {

    private static final float ERRO = 1e-4f;

    private final PosicoesVisuais posicoes = new PosicoesVisuais();

    /** Objeto do mapa com posição que o teste muda (como a regra faz com a nave). */
    private static final class Objeto implements ObjetoRenderizavel {
        Posicao posicao;
        Objeto(int x, int y) { posicao = new Posicao(x, y); }
        @Override public Posicao getPosicao() { return posicao; }
        @Override public char getSimbolo() { return '@'; }
    }

    @Test
    void objetoNovoComecaNaPropriaCasa() {
        Objeto nave = new Objeto(3, -2);

        posicoes.atualizar(List.of(nave), 0.05f);

        assertEquals(3f, posicoes.x(nave), ERRO);
        assertEquals(-2f, posicoes.y(nave), ERRO);
    }

    @Test
    void deslizaAteOAlvoSemUltrapassar() {
        Objeto nave = new Objeto(0, 0);
        posicoes.atualizar(List.of(nave), 0f);
        nave.posicao = new Posicao(1, 0); // a regra mudou a casa de uma vez

        posicoes.atualizar(List.of(nave), 0.05f);
        assertEquals(0.6f, posicoes.x(nave), ERRO, "no meio do caminho");

        posicoes.atualizar(List.of(nave), 0.05f);
        assertEquals(1f, posicoes.x(nave), ERRO, "chega e para no alvo, sem passar");
        assertEquals(0f, posicoes.y(nave), ERRO);
    }

    @Test
    void andaEmLinhaRetaNaDiagonal() {
        Objeto objeto = new Objeto(0, 0);
        posicoes.atualizar(List.of(objeto), 0f);
        objeto.posicao = new Posicao(3, 4); // distância 5

        posicoes.atualizar(List.of(objeto), 2.5f / PosicoesVisuais.VELOCIDADE); // anda 2,5 casas

        assertEquals(1.5f, posicoes.x(objeto), ERRO);
        assertEquals(2f, posicoes.y(objeto), ERRO);
    }

    @Test
    void logicaNaoEsperaODesenho() {
        Objeto nave = new Objeto(0, 0);
        posicoes.atualizar(List.of(nave), 0f);
        nave.posicao = new Posicao(1, 0);
        posicoes.atualizar(List.of(nave), 0.05f);
        nave.posicao = new Posicao(2, 0); // segundo turno antes de o desenho chegar

        posicoes.atualizar(List.of(nave), 1f);

        assertEquals(2f, posicoes.x(nave), ERRO, "persegue sempre a casa atual");
    }

    @Test
    void esqueceObjetosQueSumiramDoMapa() {
        Objeto nave = new Objeto(0, 0);
        Objeto passageiro = new Objeto(2, 2);
        posicoes.atualizar(List.of(nave, passageiro), 0f);

        posicoes.atualizar(List.of(nave), 0f); // passageiro embarcou

        assertEquals(1, posicoes.quantidade());
    }

    @Test
    void guardaPorIdentidadeEnaoPorIgualdade() {
        // records iguais (mesma posição) continuam sendo dois objetos diferentes
        PlataformaDePouso a = new PlataformaDePouso(new Posicao(0, 0));
        PlataformaDePouso b = new PlataformaDePouso(new Posicao(0, 0));

        posicoes.atualizar(List.of(a, b), 0f);

        assertEquals(2, posicoes.quantidade());
    }
}
