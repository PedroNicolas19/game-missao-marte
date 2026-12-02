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
 */
public class Lwjgl3Launcher {

    public static void main(String[] args) {
        Random random = new Random();
        FabricaMissao fabricaMissao = new FabricaMissao(random);
        ServicoRanking servicoRanking = new ServicoRanking(new RepositorioRankingJson(Paths.get("ranking.json")));
        MissaoMarteJogo jogo = new MissaoMarteJogo(fabricaMissao, servicoRanking, Clock.systemDefaultZone());

        Lwjgl3ApplicationConfiguration configuracao = new Lwjgl3ApplicationConfiguration();
        configuracao.setTitle("Missão Marte Unifor");
        configuracao.setWindowedMode(MissaoMarteJogo.LARGURA, MissaoMarteJogo.ALTURA);
        configuracao.useVsync(true);
        configuracao.setForegroundFPS(60);

        new Lwjgl3Application(jogo, configuracao);
    }
}
