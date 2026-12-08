package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.ObjetoRenderizavel;
import br.unifor.missaomarte.dominio.Posicao;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Posição de desenho de cada objeto do mapa, em casas (com fração), separada da
 * posição lógica. A regra muda a casa de uma vez; o desenho persegue a casa nova a
 * uma velocidade fixa, em linha reta, sem passar do alvo. A lógica nunca espera o
 * desenho: dois turnos seguidos só mudam o alvo.
 *
 * Os objetos são guardados por identidade (IdentityHashMap), sem mexer no domínio.
 * Quem some do mapa (passageiro embarcado) é esquecido.
 */
final class PosicoesVisuais {

    /** Casas por segundo. */
    static final float VELOCIDADE = 12f;

    private final Map<ObjetoRenderizavel, float[]> pontos = new IdentityHashMap<>();

    /** Avança o desenho de todos os objetos visíveis e esquece os que não estão mais na lista. */
    void atualizar(Collection<? extends ObjetoRenderizavel> visiveis, float delta) {
        Set<ObjetoRenderizavel> presentes = Collections.newSetFromMap(new IdentityHashMap<>());
        presentes.addAll(visiveis);
        pontos.keySet().retainAll(presentes);

        float passo = VELOCIDADE * delta;
        for (ObjetoRenderizavel objeto : visiveis) {
            Posicao alvo = objeto.getPosicao();
            float[] ponto = pontos.get(objeto);
            if (ponto == null) {
                // objeto novo começa na própria casa, sem deslizar
                pontos.put(objeto, new float[]{alvo.x(), alvo.y()});
            } else {
                perseguir(ponto, alvo.x(), alvo.y(), passo);
            }
        }
    }

    private static void perseguir(float[] ponto, float alvoX, float alvoY, float passo) {
        float dx = alvoX - ponto[0];
        float dy = alvoY - ponto[1];
        float distancia = (float) Math.sqrt(dx * dx + dy * dy);
        if (distancia <= passo || distancia == 0f) {
            ponto[0] = alvoX;
            ponto[1] = alvoY;
        } else {
            ponto[0] += dx / distancia * passo;
            ponto[1] += dy / distancia * passo;
        }
    }

    /** x de desenho, em casas. Objeto ainda desconhecido fica na própria casa. */
    float x(ObjetoRenderizavel objeto) {
        float[] ponto = pontos.get(objeto);
        return ponto != null ? ponto[0] : objeto.getPosicao().x();
    }

    float y(ObjetoRenderizavel objeto) {
        float[] ponto = pontos.get(objeto);
        return ponto != null ? ponto[1] : objeto.getPosicao().y();
    }

    int quantidade() {
        return pontos.size();
    }
}
