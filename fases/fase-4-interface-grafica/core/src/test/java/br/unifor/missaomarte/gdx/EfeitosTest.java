package br.unifor.missaomarte.gdx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Efeitos de uma execução e textos flutuantes, sem desenhar nada. */
class EfeitosTest {

    @Test
    void quadrosDistribuidosIgualmentePelaDuracao() {
        // explosão: 6 quadros de 0,08 s (0,48 s no total)
        EfeitoAnimado explosao = new EfeitoAnimado(Imagem.EXPLOSAO, 0, 0);
        assertEquals(0, explosao.quadroAtual());

        explosao.atualizar(0.09f);
        assertEquals(1, explosao.quadroAtual());

        explosao.atualizar(0.38f);
        assertEquals(5, explosao.quadroAtual(), "último quadro");
        assertFalse(explosao.terminou());

        explosao.atualizar(0.5f);
        assertEquals(5, explosao.quadroAtual(), "não passa do último quadro");
        assertTrue(explosao.terminou());
    }

    @Test
    void efeitoETextoSaoRemovidosAoTerminar() {
        Efeitos efeitos = new Efeitos();
        efeitos.adicionar(new EfeitoAnimado(Imagem.BRILHO, 1, 1));
        efeitos.adicionar(new TextoFlutuante("+30", TextoFlutuante.Tom.POSITIVO, 1, 1));

        efeitos.atualizar(0.2f);
        assertEquals(1, efeitos.getAnimacoes().size());
        assertEquals(1, efeitos.getTextos().size());

        efeitos.atualizar(2f);
        assertTrue(efeitos.getAnimacoes().isEmpty());
        assertTrue(efeitos.getTextos().isEmpty());
    }

    @Test
    void textoSobeEFicaTransparente() {
        TextoFlutuante texto = new TextoFlutuante("-1 vida", TextoFlutuante.Tom.NEGATIVO, 2, 3);
        assertEquals(3f, texto.getY(), 1e-4f);
        assertEquals(1f, texto.alfa(), 1e-4f);

        texto.atualizar(TextoFlutuante.DURACAO / 2f);
        // no jogo o y cresce para baixo: subir é diminuir o y
        assertEquals(3f - TextoFlutuante.SUBIDA / 2f, texto.getY(), 1e-4f);
        assertEquals(0.5f, texto.alfa(), 1e-4f);
        assertEquals(2f, texto.getX(), "não anda para os lados");

        texto.atualizar(TextoFlutuante.DURACAO);
        assertEquals(0f, texto.alfa(), 1e-4f);
        assertTrue(texto.terminou());
    }
}
