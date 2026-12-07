package br.unifor.missaomarte.gdx;

import java.util.Map;

/**
 * Escolhe a imagem de um objeto do mapa a partir do símbolo que o próprio objeto
 * informa (ObjetoRenderizavel#getSimbolo). Não usa instanceof: um tipo novo no
 * domínio só precisa de uma linha aqui, e um símbolo desconhecido usa a imagem
 * genérica em vez de quebrar o desenho.
 */
final class ImagemDoSimbolo {

    private static final Map<Character, Imagem> POR_SIMBOLO = Map.of(
            '@', Imagem.NAVE,
            'L', Imagem.BASE,
            '#', Imagem.ASTEROIDE,
            'X', Imagem.INIMIGO,
            'P', Imagem.PASSAGEIRO_PROFESSOR,
            'E', Imagem.PASSAGEIRO_ENGENHEIRO,
            'T', Imagem.PASSAGEIRO_ASTRONAUTA);

    private ImagemDoSimbolo() {
    }

    static Imagem de(char simbolo) {
        return POR_SIMBOLO.getOrDefault(simbolo, Imagem.DESCONHECIDO);
    }
}
