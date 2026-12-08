package br.unifor.missaomarte.android;

import android.os.Bundle;
import android.util.Log;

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
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import java.io.File;
import java.time.Clock;
import java.util.Random;

/**
 * Ponto de entrada no Android (composition root), o equivalente do
 * Lwjgl3Launcher: monta as MESMAS peças do desktop e entrega o jogo ao libGDX.
 * Não tem regra do jogo.
 *
 * O que muda em relação ao desktop:
 * <ul>
 *   <li>ranking local do convidado na pasta privada do aplicativo (getFilesDir);</li>
 *   <li>servidor padrão vindo do build (-PservidorPadrao, em BuildConfig);</li>
 *   <li>plataforma com toque e caixa de texto nativa.</li>
 * </ul>
 */
public class AndroidLauncher extends AndroidApplication {

    private static final String TAG = "AndroidLauncher";

    @Override
    protected void onCreate(Bundle estadoSalvo) {
        super.onCreate(estadoSalvo);

        FabricaMissao fabricaMissao = new FabricaMissao(new Random());
        // Pasta privada: só este aplicativo lê e escreve, e ela some se o app for desinstalado.
        File arquivoDoRanking = new File(getFilesDir(), "ranking.json");
        ServicoRanking servicoRanking = new ServicoRanking(new RepositorioRankingJson(arquivoDoRanking.toPath()));

        ConfiguracaoDoServidor padrao = EnderecoDoServidor.padraoDoLancador(
                BuildConfig.SERVIDOR_PADRAO, aviso -> Log.w(TAG, aviso));
        Log.i(TAG, "servidor padrão: " + padrao);
        // As Preferences só existem depois do create() do jogo: o armazém é criado na primeira leitura.
        EnderecoDoServidor endereco = new EnderecoDoServidor(padrao,
                () -> new PreferenciasComoArmazem(Gdx.app.getPreferences(PreferenciasComoArmazem.NOME)));
        ServidorHttp servidor = new ServidorHttp(endereco::atual);

        MissaoMarteJogo jogo = new MissaoMarteJogo(fabricaMissao, servicoRanking, servidor, endereco,
                Clock.systemDefaultZone(), true, Plataforma.ANDROID);

        AndroidApplicationConfiguration configuracao = new AndroidApplicationConfiguration();
        configuracao.useImmersiveMode = true; // esconde as barras do sistema durante o jogo
        configuracao.useAccelerometer = false;
        configuracao.useCompass = false;
        initialize(jogo, configuracao);
    }
}
