package br.unifor.missaomarte.lwjgl3;

import br.unifor.missaomarte.aplicacao.FabricaMissao;
import br.unifor.missaomarte.aplicacao.ServicoRanking;
import br.unifor.missaomarte.gdx.MissaoMarteJogo;
import br.unifor.missaomarte.infraestrutura.RepositorioRankingJson;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

import java.nio.file.Paths;
import java.time.Clock;
import java.util.Random;

/**
 * Ponto de entrada no desktop (composition root): cria as peças concretas, liga
 * umas às outras e abre a janela. Assim como o Main da Fase 2, não tem regra do jogo.
 *
 * Opções (propriedades de sistema):
 * <ul>
 *   <li>-Dmissaomarte.semente=N: fixa a semente do sorteio; com a mesma semente e
 *       as mesmas teclas, o mapa e os movimentos dos inimigos se repetem;</li>
 *   <li>-Dmissaomarte.semaudio=true: não abre o dispositivo de som (máquinas sem placa de som).</li>
 * </ul>
 */
public class Lwjgl3Launcher {

    public static void main(String[] args) {
        Random random = criarRandom(System.getProperty("missaomarte.semente"));
        boolean semAudio = Boolean.parseBoolean(System.getProperty("missaomarte.semaudio", "false"));

        FabricaMissao fabricaMissao = new FabricaMissao(random);
        ServicoRanking servicoRanking = new ServicoRanking(new RepositorioRankingJson(Paths.get("ranking.json")));
        MissaoMarteJogo jogo = new MissaoMarteJogo(fabricaMissao, servicoRanking, Clock.systemDefaultZone(),
                !semAudio);

        Lwjgl3ApplicationConfiguration configuracao = new Lwjgl3ApplicationConfiguration();
        configuracao.setTitle("Missão Marte Unifor");
        configuracao.setWindowedMode(MissaoMarteJogo.LARGURA, MissaoMarteJogo.ALTURA);
        configuracao.useVsync(true);
        configuracao.setForegroundFPS(60);
        configuracao.disableAudio(semAudio);

        new Lwjgl3Application(jogo, configuracao);
    }

    private static Random criarRandom(String semente) {
        if (semente == null || semente.isBlank()) {
            return new Random();
        }
        try {
            long valor = Long.parseLong(semente.trim());
            System.out.println("[Lwjgl3Launcher] semente fixa: " + valor);
            return new Random(valor);
        } catch (NumberFormatException e) {
            System.out.println("[Lwjgl3Launcher] semente inválida (" + semente + "), usando sorteio normal");
            return new Random();
        }
    }
}
