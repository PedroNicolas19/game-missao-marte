package br.unifor.missaomarte.gdx.toque;

import br.unifor.missaomarte.aplicacao.Acao;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Botões virtuais: retângulos, layout em várias larguras, botão em ação, repetição e ponteiros. */
class ControleDeToqueTest {

    /** 4:3 (800), 16:10 (960), 16:9 (1066), 20:9 (1333) e mais largo (1500); 940 fica logo abaixo do mínimo da faixa. */
    private static final float[] LARGURAS = {800f, 940f, 960f, 1066.67f, 1333.33f, 1500f};

    @Test
    void retanguloContemOPontoInclusiveNasBordas() {
        Retangulo r = new Retangulo(10, 20, 100, 50);
        assertTrue(r.contem(10, 20));
        assertTrue(r.contem(110, 70));
        assertTrue(r.contem(60, 45));
        assertFalse(r.contem(9.9f, 45));
        assertFalse(r.contem(60, 70.1f));
    }

    @Test
    void retangulosQueSoEncostamNaoSeSobrepoem() {
        Retangulo a = new Retangulo(0, 0, 10, 10);
        assertFalse(a.sobrepoe(new Retangulo(10, 0, 10, 10)));
        assertTrue(a.sobrepoe(new Retangulo(9, 9, 10, 10)));
        assertTrue(new Retangulo(2, 2, 2, 2).dentroDe(a));
        assertFalse(new Retangulo(5, 5, 10, 2).dentroDe(a));
    }

    @Test
    void botoesFicamDentroDaAreaESemSobreposicaoEmTodasAsLarguras() {
        ControleDeToque controle = new ControleDeToque();
        for (float largura : LARGURAS) {
            controle.organizar(largura);
            Retangulo area = controle.getArea();
            List<Map.Entry<BotaoVirtual, Retangulo>> itens = new ArrayList<>(controle.getRetangulos().entrySet());
            assertEquals(BotaoVirtual.values().length, itens.size());
            for (int i = 0; i < itens.size(); i++) {
                Retangulo r = itens.get(i).getValue();
                assertTrue(r.dentroDe(area), itens.get(i).getKey() + " fora da área em " + largura);
                assertTrue(r.largura() >= 40 && r.altura() >= 30, "botão pequeno demais em " + largura);
                for (int j = i + 1; j < itens.size(); j++) {
                    assertFalse(r.sobrepoe(itens.get(j).getValue()),
                            itens.get(i).getKey() + " sobre " + itens.get(j).getKey() + " em " + largura);
                }
            }
        }
    }

    @Test
    void telaLargaUsaAFaixaExtraSemCobrirOMundo() {
        ControleDeToque controle = new ControleDeToque();
        controle.organizar(1333.33f);
        assertTrue(controle.isNaFaixaExtra());
        for (Retangulo r : controle.getRetangulos().values()) {
            assertTrue(r.x() >= ControleDeToque.LARGURA_BASE, "botão por cima do mundo de 800 px");
        }
    }

    @Test
    void tela43SemFaixaExtraUsaAAreaSobreOPainel() {
        ControleDeToque controle = new ControleDeToque();
        controle.organizar(800f);
        assertFalse(controle.isNaFaixaExtra());
        assertEquals(ControleDeToque.AREA_SOBREPOSTA, controle.getArea());
        controle.organizar(940f); // faixa de 140 px: estreita demais
        assertFalse(controle.isNaFaixaExtra());
    }

    @Test
    void cadaBotaoViraAMesmaAcaoDaTecla() {
        assertEquals(Acao.CIMA, BotaoVirtual.CIMA.acao());
        assertEquals(Acao.BAIXO, BotaoVirtual.BAIXO.acao());
        assertEquals(Acao.ESQUERDA, BotaoVirtual.ESQUERDA.acao());
        assertEquals(Acao.DIREITA, BotaoVirtual.DIREITA.acao());
        assertEquals(Acao.EMBARCAR, BotaoVirtual.EMBARCAR.acao());
        assertEquals(Acao.SAIR, BotaoVirtual.ABORTAR.acao());
        assertNull(BotaoVirtual.SOM.acao(), "o som não é um turno da partida");
    }

    @Test
    void soAsSetasRepetem() {
        for (BotaoVirtual botao : BotaoVirtual.values()) {
            boolean seta = botao.acao() == Acao.CIMA || botao.acao() == Acao.BAIXO
                    || botao.acao() == Acao.ESQUERDA || botao.acao() == Acao.DIREITA;
            assertEquals(seta, botao.repete(), botao.name());
        }
    }

    @Test
    void tocarNoCentroDeCadaBotaoEncontraEle() {
        ControleDeToque controle = new ControleDeToque();
        controle.organizar(1066.67f);
        for (Map.Entry<BotaoVirtual, Retangulo> item : controle.getRetangulos().entrySet()) {
            Retangulo r = item.getValue();
            assertSame(item.getKey(), controle.botaoEm(r.centroX(), r.centroY()));
        }
        assertNull(controle.botaoEm(100, 300), "o mapa não é botão");
    }

    @Test
    void cadaPonteiroSoltaSoOProprioBotao() {
        ControleDeToque controle = new ControleDeToque();
        controle.organizar(1333.33f);
        Retangulo cima = controle.retanguloDe(BotaoVirtual.CIMA);
        Retangulo embarcar = controle.retanguloDe(BotaoVirtual.EMBARCAR);

        assertSame(BotaoVirtual.CIMA, controle.tocar(0, cima.centroX(), cima.centroY()));
        assertSame(BotaoVirtual.EMBARCAR, controle.tocar(1, embarcar.centroX(), embarcar.centroY()));
        assertTrue(controle.isSegurado(BotaoVirtual.CIMA));

        assertSame(BotaoVirtual.EMBARCAR, controle.soltar(1));
        assertTrue(controle.isSegurado(BotaoVirtual.CIMA), "soltar o outro dedo não solta a seta");
        assertSame(BotaoVirtual.CIMA, controle.seguradoPor(0));

        assertSame(BotaoVirtual.CIMA, controle.soltar(0));
        assertFalse(controle.isSegurado(BotaoVirtual.CIMA));
        assertNull(controle.soltar(0));
    }

    @Test
    void toqueForaDosBotoesNaoSeguraNada() {
        ControleDeToque controle = new ControleDeToque();
        assertNull(controle.tocar(0, 5, 5));
        assertNull(controle.seguradoPor(0));
    }

    @Test
    void areaDeToqueDevolveAPrimeiraQueContemOPonto() {
        AreaDeToque linha = AreaDeToque.linha(0, 0, 100, 30, 8);
        AreaDeToque botao = AreaDeToque.botao(0, 0, 50, 30, 66, "Ok");
        assertSame(linha, AreaDeToque.em(List.of(linha, botao), 10, 10));
        assertNull(AreaDeToque.em(List.of(linha, botao), 200, 10));
        assertTrue(botao.isBotao());
        assertFalse(linha.isBotao());
    }
}
