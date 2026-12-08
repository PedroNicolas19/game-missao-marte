package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Carrega uma única vez todas as imagens e sons do catálogo com o AssetManager e
 * entrega Texture, TextureRegion, Animation, Sound e Music prontos.
 *
 * O AssetManager é um campo de instância, e não static: no Android a aplicação
 * pode ser recriada com um contexto OpenGL novo, e um gerenciador estático
 * guardaria texturas mortas. Quem cria os recursos é o jogo, em create(), e quem
 * libera é o jogo, em dispose(); as telas só pedem o que precisam.
 */
final class Recursos implements Disposable {

    private static final String TAG = "Recursos";

    private final AssetManager gerenciador = new AssetManager();
    private final boolean comAudio;
    private final Map<Imagem, TextureRegion[]> quadros = new EnumMap<>(Imagem.class);
    private final Map<Imagem, Animation<TextureRegion>> animacoes = new EnumMap<>(Imagem.class);
    private boolean prontos;

    Recursos(boolean comAudio) {
        this.comAudio = comAudio;
    }

    /** Põe tudo na fila. load() só enfileira: nada está disponível antes de update() terminar. */
    void enfileirar() {
        for (Imagem imagem : Imagem.values()) {
            gerenciador.load(imagem.getCaminho(), Texture.class);
        }
        if (comAudio) {
            for (Som som : Som.values()) {
                if (som.isMusica()) {
                    gerenciador.load(som.getCaminho(), Music.class);
                } else {
                    gerenciador.load(som.getCaminho(), Sound.class);
                }
            }
        }
    }

    /**
     * Carrega mais um pedaço da fila (chamado a cada quadro pela tela de carregamento).
     *
     * @return true quando tudo terminou de carregar e as animações foram montadas
     */
    boolean atualizarCarga() {
        if (prontos) {
            return true;
        }
        if (gerenciador.update()) {
            montar();
        }
        return prontos;
    }

    /** De 0 a 1. */
    float getProgresso() {
        return gerenciador.getProgress();
    }

    /** Recorta as faixas de quadros e cria as animações. */
    private void montar() {
        for (Imagem imagem : Imagem.values()) {
            Texture textura = gerenciador.get(imagem.getCaminho(), Texture.class);
            textura.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            TextureRegion[] linha = TextureRegion.split(textura, imagem.getLarguraQuadro(),
                    imagem.getAlturaQuadro())[0];
            quadros.put(imagem, linha);
            if (imagem.isAnimada()) {
                animacoes.put(imagem, new Animation<>(imagem.getSegundosPorQuadro(), linha));
            }
        }
        prontos = true;
        int sons = comAudio ? Som.values().length : 0;
        Gdx.app.log(TAG, "carregados: " + Imagem.values().length + " imagens e " + sons + " sons"
                + (comAudio ? "" : " (áudio desativado)"));
    }

    boolean isComAudio() {
        return comAudio;
    }

    /** Primeiro (ou único) quadro da imagem. */
    TextureRegion regiao(Imagem imagem) {
        return quadros.get(imagem)[0];
    }

    TextureRegion quadro(Imagem imagem, int indice) {
        return quadros.get(imagem)[indice];
    }

    /** Quadro de uma animação em laço no instante dado. */
    TextureRegion quadroEmLaco(Imagem imagem, float tempo) {
        Animation<TextureRegion> animacao = animacoes.get(imagem);
        return animacao == null ? regiao(imagem) : animacao.getKeyFrame(tempo, true);
    }

    Sound som(Som som) {
        return gerenciador.get(som.getCaminho(), Sound.class);
    }

    Music musica() {
        return gerenciador.get(Som.MUSICA.getCaminho(), Music.class);
    }

    /** Libera texturas, sons e música de uma vez: quem carregou pelo AssetManager libera por ele. */
    @Override
    public void dispose() {
        gerenciador.dispose();
    }
}
