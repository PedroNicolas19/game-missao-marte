package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Direcao;
import br.unifor.missaomarte.dominio.Inimigo;
import br.unifor.missaomarte.dominio.Mapa;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.MovimentoAleatorio;
import br.unifor.missaomarte.dominio.MovimentoPerseguidor;
import br.unifor.missaomarte.dominio.ObjetoRenderizavel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;

/** O modo de jogo escolhe o movimento dos inimigos sem mudar o mapa sorteado. */
class FabricaMissaoModoTest {

    private static final long SEMENTE = 4;

    /** Tudo o que está no mapa, como "símbolo@posição", na ordem da montagem. */
    private static List<String> cenario(Missao missao) {
        List<ObjetoRenderizavel> objetos = new ArrayList<>();
        objetos.add(missao.getNave());
        objetos.addAll(missao.getPassageiros());
        objetos.addAll(missao.getAsteroides());
        objetos.addAll(missao.getInimigos());
        List<String> cenario = new ArrayList<>();
        for (ObjetoRenderizavel o : objetos) {
            cenario.add(o.getSimbolo() + "@" + o.getPosicao());
        }
        return cenario;
    }

    @ParameterizedTest
    @EnumSource(Dificuldade.class)
    void modoClassicoEIgualAoCriarDasFasesAnteriores(Dificuldade dificuldade) {
        Random sorteioAntigo = new Random(SEMENTE);
        Random sorteioNovo = new Random(SEMENTE);
        Missao antiga = new FabricaMissao(sorteioAntigo).criar(dificuldade, new Mapa(5));
        Missao nova = new FabricaMissao(sorteioNovo).criar(dificuldade, new Mapa(5), ModoDeJogo.CLASSICO);
        assertEquals(cenario(antiga), cenario(nova));

        // Os mesmos turnos levam os inimigos aos mesmos lugares: o sorteio é consumido igual.
        for (Direcao direcao : new Direcao[]{Direcao.BAIXO, Direcao.DIREITA, Direcao.DIREITA, Direcao.CIMA}) {
            antiga.mover(direcao);
            nova.mover(direcao);
            assertEquals(cenario(antiga), cenario(nova));
        }
        assertEquals(sorteioAntigo.nextLong(), sorteioNovo.nextLong());
    }

    @ParameterizedTest
    @EnumSource(Dificuldade.class)
    void perseguicaoTemOMesmoMapaComOutrosInimigos(Dificuldade dificuldade) {
        Missao classica = new FabricaMissao(new Random(SEMENTE)).criar(dificuldade, new Mapa(5), ModoDeJogo.CLASSICO);
        Missao perseguicao = new FabricaMissao(new Random(SEMENTE)).criar(dificuldade, new Mapa(5), ModoDeJogo.PERSEGUICAO);

        List<String> esperado = new ArrayList<>();
        for (String item : cenario(classica)) {
            esperado.add(item.startsWith("X@") ? "C" + item.substring(1) : item);
        }
        assertEquals(esperado, cenario(perseguicao));
        assertEquals(dificuldade.getQuantidadeInimigos(), perseguicao.getInimigos().size());
    }

    @Test
    void cadaInimigoTemOSeuMovimento() {
        Missao missao = new FabricaMissao(new Random(SEMENTE)).criar(Dificuldade.DIFICIL, new Mapa(5), ModoDeJogo.PERSEGUICAO);
        List<Inimigo> inimigos = missao.getInimigos();
        for (Inimigo inimigo : inimigos) {
            assertInstanceOf(MovimentoPerseguidor.class, inimigo.getMovimento());
        }
        assertNotSame(inimigos.get(0).getMovimento(), inimigos.get(1).getMovimento());
        assertNotSame(inimigos.get(1).getMovimento(), inimigos.get(2).getMovimento());
    }

    @Test
    void criarSemModoEOClassico() {
        Missao missao = new FabricaMissao(new Random(SEMENTE)).criar(Dificuldade.MEDIO, new Mapa(5));
        for (Inimigo inimigo : missao.getInimigos()) {
            assertInstanceOf(MovimentoAleatorio.class, inimigo.getMovimento());
        }
    }
}
