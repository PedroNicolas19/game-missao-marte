package br.unifor.missaomarte.gdx;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Escolhe a imagem de um objeto do mapa a partir do símbolo que o próprio objeto
 * informa (ObjetoRenderizavel#getSimbolo). Não usa instanceof: um tipo novo no
 * domínio só precisa de uma linha aqui, e um símbolo desconhecido usa a imagem
 * genérica em vez de quebrar o desenho.
 */
final class ImagemDoSimbolo {

    // Map.of é do Java 9 (API 30 no Android); o HashMap funciona desde o Android 1.
    private static final Map<Character, Imagem> POR_SIMBOLO;

    static {
        Map<Character, Imagem> mapa = new HashMap<>();
        mapa.put('@', Imagem.NAVE);
        mapa.put('L', Imagem.BASE);
        mapa.put('#', Imagem.ASTEROIDE);
        mapa.put('X', Imagem.INIMIGO);
        mapa.put('C', Imagem.PERSEGUIDOR);
        mapa.put('P', Imagem.PASSAGEIRO_PROFESSOR);
        mapa.put('E', Imagem.PASSAGEIRO_ENGENHEIRO);
        mapa.put('T', Imagem.PASSAGEIRO_ASTRONAUTA);
        POR_SIMBOLO = Collections.unmodifiableMap(mapa);
    }

    private ImagemDoSimbolo() {
    }

    static Imagem de(char simbolo) {
        return POR_SIMBOLO.getOrDefault(simbolo, Imagem.DESCONHECIDO);
    }
}
