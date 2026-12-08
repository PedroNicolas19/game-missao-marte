package br.unifor.missaomarte.lwjgl3;

import br.unifor.missaomarte.aplicacao.FabricaMissao;
import br.unifor.missaomarte.aplicacao.ServicoRanking;
import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoDoServidor;
import br.unifor.missaomarte.aplicacao.servidor.EnderecoDoServidor;
import br.unifor.missaomarte.gdx.MissaoMarteJogo;
import br.unifor.missaomarte.gdx.Plataforma;
import br.unifor.missaomarte.gdx.PreferenciasComoArmazem;
import br.unifor.missaomarte.gdx.rede.ServidorHttp;
import br.unifor.missaomarte.infraestrutura.RepositorioRankingJson;
import com.badlogic.gdx.Gdx;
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
 *   <li>-Dmissaomarte.semaudio=true: não abre o dispositivo de som (máquinas sem placa de som);</li>
 *   <li>-Dmissaomarte.servidor=URL: servidor de ranking PADRÃO (sem ela, http://localhost:8080).
 *       O endereço salvo na tela de configuração (menu, opção 6) tem precedência;</li>
 *   <li>-Dmissaomarte.toque=true: modo toque, para testar sem celular. O mouse faz o
 *       papel do dedo, aparecem os botões virtuais e a janela fica larga como um
 *       celular deitado (20:9). Sem ela, o jogo é o mesmo da Fase 5.</li>
 * </ul>
 */
public class Lwjgl3Launcher {

    /** Janela do modo toque: 1200 x 540 tem a proporção de um celular deitado (20:9). */
    static final int LARGURA_TOQUE = 1200;
    static final int ALTURA_TOQUE = 540;

    public static void main(String[] args) {
        Random random = criarRandom(System.getProperty("missaomarte.semente"));
        boolean semAudio = Boolean.parseBoolean(System.getProperty("missaomarte.semaudio", "false"));
        boolean toque = Boolean.parseBoolean(System.getProperty("missaomarte.toque", "false"));

        FabricaMissao fabricaMissao = new FabricaMissao(random);
        ServicoRanking servicoRanking = new ServicoRanking(new RepositorioRankingJson(Paths.get("ranking.json")));
        ConfiguracaoDoServidor padrao = EnderecoDoServidor.padraoDoLancador(
                System.getProperty("missaomarte.servidor"), aviso -> System.out.println("[Lwjgl3Launcher] " + aviso));
        System.out.println("[Lwjgl3Launcher] servidor padrão: " + padrao + (toque ? " | modo toque" : ""));
        // As Preferences só existem depois do create() do jogo: o armazém é criado na primeira leitura.
        EnderecoDoServidor endereco = new EnderecoDoServidor(padrao,
                () -> new PreferenciasComoArmazem(Gdx.app.getPreferences(PreferenciasComoArmazem.NOME)));
        ServidorHttp servidor = new ServidorHttp(endereco::atual);
        MissaoMarteJogo jogo = new MissaoMarteJogo(fabricaMissao, servicoRanking, servidor, endereco,
                Clock.systemDefaultZone(), !semAudio, Plataforma.desktop(toque));

        Lwjgl3ApplicationConfiguration configuracao = new Lwjgl3ApplicationConfiguration();
        configuracao.setTitle(toque ? "Missão Marte Unifor (modo toque)" : "Missão Marte Unifor");
        if (toque) {
            configuracao.setWindowedMode(LARGURA_TOQUE, ALTURA_TOQUE);
        } else {
            configuracao.setWindowedMode(MissaoMarteJogo.LARGURA, MissaoMarteJogo.ALTURA);
        }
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
