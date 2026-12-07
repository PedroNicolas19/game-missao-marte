package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;

/**
 * Toca os efeitos e a música e controla o mudo. Não carrega nem libera arquivos:
 * isso é do Recursos. Com o áudio desativado (máquina sem placa de som), todos os
 * métodos simplesmente não fazem nada.
 */
final class TocadorDeSom {

    private static final String TAG = "TocadorDeSom";
    private static final float VOLUME_EFEITOS = 0.8f;
    private static final float VOLUME_MUSICA = 0.35f;

    private final Recursos recursos;
    private boolean mudo;
    /** A música foi pausada pelo fim da partida (vitória ou derrota) e deve voltar no menu. */
    private boolean musicaPausada;

    TocadorDeSom(Recursos recursos) {
        this.recursos = recursos;
    }

    void tocar(Som som) {
        if (!recursos.isComAudio() || mudo || som.isMusica()) {
            return;
        }
        recursos.som(som).play(VOLUME_EFEITOS);
    }

    /** Começa a música em laço (chamado uma vez, ao terminar o carregamento). */
    void iniciarMusica() {
        if (!recursos.isComAudio()) {
            return;
        }
        Music musica = recursos.musica();
        musica.setLooping(true);
        musica.setVolume(mudo ? 0f : VOLUME_MUSICA);
        musica.play();
    }

    /** Pausa para o som de vitória ou derrota ser ouvido. */
    void pausarMusica() {
        if (!recursos.isComAudio()) {
            return;
        }
        recursos.musica().pause();
        musicaPausada = true;
    }

    /** Volta a tocar se foi pausada no fim de uma partida. */
    void retomarMusica() {
        if (!recursos.isComAudio() || !musicaPausada) {
            return;
        }
        recursos.musica().play();
        musicaPausada = false;
    }

    void alternarMudo() {
        mudo = !mudo;
        if (recursos.isComAudio()) {
            recursos.musica().setVolume(mudo ? 0f : VOLUME_MUSICA);
        }
        Gdx.app.log(TAG, mudo ? "som desligado" : "som ligado");
    }

    boolean isMudo() {
        return mudo;
    }

    boolean isComAudio() {
        return recursos.isComAudio();
    }

    /** Texto do HUD: "ligado", "mudo" ou "desativado". */
    String descricao() {
        if (!recursos.isComAudio()) {
            return "desativado";
        }
        return mudo ? "mudo" : "ligado";
    }
}
