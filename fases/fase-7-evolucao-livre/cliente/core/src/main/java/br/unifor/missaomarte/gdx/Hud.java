package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.ModoDeJogo;
import br.unifor.missaomarte.aplicacao.Partida;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Nave;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.List;

/**
 * HUD da partida, desenhado depois do mundo e só de leitura: consulta a Partida
 * e a Missao e não muda nada.
 *
 * <ul>
 *   <li>barra superior: vidas, pontuação, tempo e estado do som;</li>
 *   <li>painel lateral: piloto, dificuldade, vagas da nave, progresso do resgate,
 *       passageiros restantes, movimentos e mensagens do último turno;</li>
 *   <li>rodapé: controles.</li>
 * </ul>
 */
final class Hud {

    static final float BARRA_ALTURA = 36f;
    static final float RODAPE_ALTURA = 28f;
    static final float PAINEL_X = 542f;
    /** Cor do texto do modo Perseguição, a mesma do brilho do perseguidor. */
    private static final Color COR_PERSEGUIDOR = new Color(0.75f, 0.45f, 1f, 1f);
    private static final float LINHA_DO_MODO = 22f;

    private static final float PAINEL_LARGURA = MissaoMarteJogo.LARGURA - PAINEL_X - 10f;
    private static final float TOPO = MissaoMarteJogo.ALTURA;
    private static final float ICONE = 26f;
    private static final Color LARANJA = new Color(1f, 0.65f, 0.25f, 1f);
    private static final String CONTROLES =
            "WASD/setas: mover (segure para repetir)   E: embarcar   P: pausa   M: som   Q/Esc: sair";
    /** Rodapé do modo toque (Fase 6): os botões ficam à direita, e a tecla Voltar do Android aborta. */
    private static final String CONTROLES_TOQUE =
            "Toque nos botões (segure uma seta para repetir)   |   Abortar ou Voltar: sair da missão";

    private final Partida partida;
    private final Missao missao;
    private final Recursos recursos;
    private final TocadorDeSom tocador;
    private final String controles;
    private final boolean toque;
    private final Escritor escritor = new Escritor();

    /** @param toque true: o rodapé explica os botões de toque, e não as teclas */
    Hud(Partida partida, Recursos recursos, TocadorDeSom tocador, boolean toque) {
        this.partida = partida;
        this.missao = partida.getMissao();
        this.recursos = recursos;
        this.tocador = tocador;
        this.controles = toque ? CONTROLES_TOQUE : CONTROLES;
        this.toque = toque;
    }

    /** Fundos translúcidos e a barra de progresso (ShapeRenderer aberto, mistura ligada). */
    void desenharFormas(ShapeRenderer formas) {
        formas.setColor(0f, 0f, 0f, 0.6f);
        formas.rect(0, TOPO - BARRA_ALTURA, MissaoMarteJogo.LARGURA, BARRA_ALTURA);
        formas.rect(0, 0, MissaoMarteJogo.LARGURA, RODAPE_ALTURA);
        formas.setColor(0.05f, 0.02f, 0.08f, 0.62f);
        formas.rect(PAINEL_X, RODAPE_ALTURA + 8, PAINEL_LARGURA, TOPO - BARRA_ALTURA - RODAPE_ALTURA - 16);

        // progresso do resgate: passageiros a bordo / total da dificuldade
        float x = PAINEL_X + 14, y = 400 - deslocamentoDoModo(), largura = PAINEL_LARGURA - 28, altura = 12;
        formas.setColor(0.25f, 0.25f, 0.3f, 0.9f);
        formas.rect(x, y, largura, altura);
        formas.setColor(0.35f, 0.85f, 0.45f, 1f);
        formas.rect(x, y, largura * fracaoResgatada(), altura);
    }

    /**
     * Quanto o painel lateral desce para caber a linha "Inimigos" do modo Perseguição.
     * No modo clássico é zero, e o painel fica igual ao das fases anteriores.
     */
    private float deslocamentoDoModo() {
        return partida.getModo() == ModoDeJogo.PERSEGUICAO ? LINHA_DO_MODO : 0f;
    }

    private float fracaoResgatada() {
        int total = partida.getDificuldade().getQuantidadePassageiros();
        return total == 0 ? 1f : missao.getNave().getQuantidadeABordo() / (float) total;
    }

    /** Ícones e textos (SpriteBatch aberto). */
    void desenharTextos(SpriteBatch batch, BitmapFont fonte, List<String> mensagens) {
        Nave nave = missao.getNave();
        float base = TOPO - BARRA_ALTURA + 5;

        // ---- barra superior
        for (int i = 0; i < Nave.VIDAS_INICIAIS; i++) {
            Imagem icone = i < nave.getVidas() ? Imagem.ICONE_VIDA : Imagem.ICONE_VIDA_VAZIA;
            batch.draw(recursos.regiao(icone), 12 + i * (ICONE + 4), base, ICONE, ICONE);
        }
        float textoY = TOPO - 11;
        escritor.escrever(batch, fonte, "Pontuação: " + missao.getPontos(), 120, textoY, Color.WHITE);
        escritor.escrever(batch, fonte, "Tempo: " + tempoFormatado(), 260, textoY, Color.WHITE);
        escritor.escrever(batch, fonte, "Movimentos: " + missao.getMovimentos(), 380, textoY, Color.WHITE);
        escritor.escreverADireita(batch, fonte, "Som: " + tocador.descricao() + (toque ? "" : " (M)"),
                MissaoMarteJogo.LARGURA - 12, textoY, tocador.isMudo() ? Color.GRAY : Color.LIGHT_GRAY);

        // ---- painel lateral
        float x = PAINEL_X + 14;
        float y = 540;
        escritor.escrever(batch, fonte, "Piloto: " + partida.getPiloto(), x, y, LARANJA);
        y -= 22;
        escritor.escrever(batch, fonte, "Dificuldade: " + partida.getDificuldade(), x, y, Color.WHITE);
        if (partida.getModo() == ModoDeJogo.PERSEGUICAO) {
            y -= LINHA_DO_MODO;
            escritor.escrever(batch, fonte, "Inimigos: " + partida.getModo(), x, y, COR_PERSEGUIDOR);
        }

        y -= 30;
        escritor.escrever(batch, fonte, "Vagas na nave: " + nave.getQuantidadeABordo() + "/" + nave.getCapacidade(),
                x, y, Color.WHITE);
        y -= 46;
        for (int i = 0; i < nave.getCapacidade(); i++) {
            Imagem icone = i < nave.getQuantidadeABordo() ? Imagem.ICONE_VAGA_OCUPADA : Imagem.ICONE_VAGA_LIVRE;
            batch.draw(recursos.regiao(icone), x + i * (ICONE + 6), y + 10, ICONE, ICONE);
        }

        int total = partida.getDificuldade().getQuantidadePassageiros();
        y -= 4;
        escritor.escrever(batch, fonte, "Resgate: " + nave.getQuantidadeABordo() + " de " + total, x, y,
                Color.WHITE);
        y -= 44;
        escritor.escrever(batch, fonte, "Restantes no mapa: " + missao.getPassageiros().size(), x, y, Color.WHITE);

        y -= 36;
        escritor.escrever(batch, fonte, "Último turno:", x, y, Color.LIGHT_GRAY);
        y -= 22;
        if (mensagens.isEmpty()) {
            escritor.escrever(batch, fonte, "(nada a relatar)", x, y, Color.GRAY);
        }
        for (String mensagem : mensagens) {
            y -= escritor.escreverComQuebra(batch, fonte, mensagem, x, y, PAINEL_LARGURA - 28, Color.YELLOW) + 8;
        }

        // ---- rodapé
        escritor.escreverCentralizado(batch, fonte, controles, MissaoMarteJogo.LARGURA / 2f, RODAPE_ALTURA / 2f,
                Color.LIGHT_GRAY);
    }

    private String tempoFormatado() {
        long s = partida.getDuracaoSegundos();
        return String.format("%02d:%02d", s / 60, s % 60);
    }
}
