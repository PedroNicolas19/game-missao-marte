package br.unifor.missaomarte.gdx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Efeitos e textos flutuantes em andamento. Atualiza todos a cada quadro e
 * remove os que terminaram, então quem desenha só percorre as listas.
 */
final class Efeitos {

    private final List<EfeitoAnimado> animacoes = new ArrayList<>();
    private final List<TextoFlutuante> textos = new ArrayList<>();

    void adicionar(EfeitoAnimado efeito) {
        animacoes.add(efeito);
    }

    void adicionar(TextoFlutuante texto) {
        textos.add(texto);
    }

    void atualizar(float delta) {
        for (EfeitoAnimado efeito : animacoes) {
            efeito.atualizar(delta);
        }
        for (TextoFlutuante texto : textos) {
            texto.atualizar(delta);
        }
        animacoes.removeIf(EfeitoAnimado::terminou);
        textos.removeIf(TextoFlutuante::terminou);
    }

    List<EfeitoAnimado> getAnimacoes() { return Collections.unmodifiableList(animacoes); }
    List<TextoFlutuante> getTextos() { return Collections.unmodifiableList(textos); }
}
