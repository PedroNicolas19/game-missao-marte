package br.unifor.missaomarte.dominio;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O movimento aleatório é o mesmo do Inimigo das Fases 0 a 6, só mudou de classe. */
class MovimentoAleatorioTest {

    /** Cópia do Inimigo.mover da Fase 6, para comparar passo a passo. */
    private static Posicao passoDaFase6(Posicao atual, Random random, Mapa mapa) {
        Direcao[] sorteadas = {Direcao.DIREITA, Direcao.ESQUERDA, Direcao.BAIXO, Direcao.CIMA};
        Posicao destino = atual.mover(sorteadas[random.nextInt(sorteadas.length)]);
        return mapa.contem(destino) ? destino : atual;
    }

    @Test
    void mesmaSequenciaDoInimigoDaFase6() {
        Mapa mapa = new Mapa(3);
        Random sorteioNovo = new Random(4);
        Random sorteioAntigo = new Random(4);
        MovimentoAleatorio movimento = new MovimentoAleatorio();
        Posicao nova = new Posicao(1, 1);
        Posicao antiga = new Posicao(1, 1);

        for (int turno = 0; turno < 500; turno++) {
            nova = movimento.proximaPosicao(nova, Posicao.ORIGEM, mapa, sorteioNovo);
            antiga = passoDaFase6(antiga, sorteioAntigo, mapa);
            assertEquals(antiga, nova, "turno " + turno);
        }
        assertEquals(sorteioAntigo.nextLong(), sorteioNovo.nextLong(), "o sorteio continua igual depois");
    }

    @Test
    void ignoraANave() {
        Mapa mapa = new Mapa(5);
        Posicao comNaveLonge = new MovimentoAleatorio()
                .proximaPosicao(Posicao.ORIGEM, new Posicao(5, 5), mapa, new Random(9));
        Posicao comNavePerto = new MovimentoAleatorio()
                .proximaPosicao(Posicao.ORIGEM, new Posicao(-1, 0), mapa, new Random(9));
        assertEquals(comNaveLonge, comNavePerto);
    }

    @Test
    void naoSaiDoMapa() {
        Mapa mapa = new Mapa(1);
        Random random = new Random(7);
        MovimentoAleatorio movimento = new MovimentoAleatorio();
        Posicao posicao = new Posicao(1, 1);
        for (int turno = 0; turno < 500; turno++) {
            posicao = movimento.proximaPosicao(posicao, Posicao.ORIGEM, mapa, random);
            assertTrue(mapa.contem(posicao), "fora do mapa no turno " + turno);
        }
    }

    @Test
    void simboloDeSempre() {
        assertEquals('X', new MovimentoAleatorio().getSimbolo());
    }
}
