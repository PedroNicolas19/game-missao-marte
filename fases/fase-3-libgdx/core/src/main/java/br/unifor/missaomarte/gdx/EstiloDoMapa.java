package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Asteroide;
import br.unifor.missaomarte.dominio.Inimigo;
import br.unifor.missaomarte.dominio.Nave;
import br.unifor.missaomarte.dominio.ObjetoRenderizavel;
import br.unifor.missaomarte.dominio.Passageiro;
import br.unifor.missaomarte.dominio.PlataformaDePouso;
import com.badlogic.gdx.graphics.Color;

/**
 * Cor e nome de legenda de cada tipo de objeto do mapa. É decisão de aparência,
 * por isso fica na interface gráfica, e não no domínio. O símbolo vem do próprio
 * objeto (ObjetoRenderizavel).
 */
final class EstiloDoMapa {

    static final Color CELULA = new Color(0.32f, 0.14f, 0.09f, 1f);

    private static final Color NAVE = new Color(0.30f, 0.80f, 1f, 1f);
    private static final Color PASSAGEIRO = new Color(0.25f, 0.70f, 0.30f, 1f);
    private static final Color ASTEROIDE = new Color(0.50f, 0.50f, 0.55f, 1f);
    private static final Color INIMIGO = new Color(0.85f, 0.15f, 0.15f, 1f);
    private static final Color PLATAFORMA = new Color(0.90f, 0.75f, 0.20f, 1f);

    private EstiloDoMapa() {
    }

    static Color cor(ObjetoRenderizavel objeto) {
        if (objeto instanceof Nave) return NAVE;
        if (objeto instanceof Passageiro) return PASSAGEIRO;
        if (objeto instanceof Asteroide) return ASTEROIDE;
        if (objeto instanceof Inimigo) return INIMIGO;
        if (objeto instanceof PlataformaDePouso) return PLATAFORMA;
        return Color.WHITE;
    }

    static String nome(ObjetoRenderizavel objeto) {
        if (objeto instanceof Nave) return "Nave";
        if (objeto instanceof Passageiro) return ((Passageiro) objeto).getTipo();
        if (objeto instanceof Asteroide) return "Asteroide";
        if (objeto instanceof Inimigo) return "Inimigo";
        if (objeto instanceof PlataformaDePouso) return "Plataforma";
        return "?";
    }
}
