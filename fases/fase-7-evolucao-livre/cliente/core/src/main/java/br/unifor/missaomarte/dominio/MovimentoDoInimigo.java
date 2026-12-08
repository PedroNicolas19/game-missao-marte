package br.unifor.missaomarte.dominio;

import java.util.Random;

/**
 * Como um inimigo anda a cada turno (padrão Strategy, Fase 7).
 *
 * O Inimigo guarda a posição e delega a decisão do passo a uma implementação
 * desta interface. Assim, um comportamento novo é uma classe nova, sem mexer no
 * Inimigo nem na Missao. Cada inimigo recebe a sua própria instância, porque um
 * movimento pode ter estado (o perseguidor conta os turnos).
 */
public interface MovimentoDoInimigo {

    /**
     * Posição do inimigo depois deste turno. Nunca fora do mapa.
     *
     * @param atual  onde o inimigo está
     * @param nave   onde a nave está (já depois do passo do jogador)
     * @param mapa   limites do mapa
     * @param random o sorteio da partida, para os movimentos que sorteiam
     */
    Posicao proximaPosicao(Posicao atual, Posicao nave, Mapa mapa, Random random);

    /** Símbolo do inimigo no mapa: cada comportamento tem o seu, para o jogador saber qual é qual. */
    char getSimbolo();
}
