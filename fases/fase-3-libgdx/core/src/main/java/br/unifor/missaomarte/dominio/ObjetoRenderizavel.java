package br.unifor.missaomarte.dominio;

/**
 * Algo que aparece no mapa: tem uma posição e um símbolo. A interface gráfica
 * pergunta o símbolo ao próprio objeto em vez de manter uma tabela fixa, então
 * um tipo novo de passageiro ou de perigo aparece na tela sem mudar quem desenha (OCP).
 *
 * Não depende do libGDX: diz o que desenhar, e não como.
 */
public interface ObjetoRenderizavel {

    Posicao getPosicao();

    char getSimbolo();
}
