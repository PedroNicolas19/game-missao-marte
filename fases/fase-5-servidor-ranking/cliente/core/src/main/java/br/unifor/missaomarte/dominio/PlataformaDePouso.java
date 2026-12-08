package br.unifor.missaomarte.dominio;

/**
 * A plataforma de pouso ('L') vista como objeto do mapa. A regra continua em
 * {@link Mapa#getPlataforma()}; este record só dá a ela um símbolo para o desenho.
 */
public record PlataformaDePouso(Posicao posicao) implements ObjetoRenderizavel {

    public static PlataformaDePouso de(Mapa mapa) {
        return new PlataformaDePouso(mapa.getPlataforma());
    }

    @Override public Posicao getPosicao() { return posicao; }
    @Override public char getSimbolo() { return 'L'; }
}
