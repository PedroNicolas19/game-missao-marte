package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.ArmazemDeTexto;
import com.badlogic.gdx.Preferences;

/**
 * Adaptador da porta {@link ArmazemDeTexto} com as Preferences do libGDX. No
 * desktop elas viram um arquivo XML em ~/.prefs/; no Android, SharedPreferences
 * na pasta privada do aplicativo (outros aplicativos não leem).
 *
 * O lançador cria este adaptador só depois do create() do jogo, porque antes
 * disso Gdx.app ainda não existe (veja EnderecoDoServidor).
 */
public final class PreferenciasComoArmazem implements ArmazemDeTexto {

    /** Nome do arquivo de preferências do jogo. */
    public static final String NOME = "br.unifor.missaomarte";

    private final Preferences preferencias;

    public PreferenciasComoArmazem(Preferences preferencias) {
        this.preferencias = preferencias;
    }

    @Override
    public String ler(String chave) {
        return preferencias.contains(chave) ? preferencias.getString(chave, null) : null;
    }

    @Override
    public void gravar(String chave, String valor) {
        preferencias.putString(chave, valor);
    }

    @Override
    public void remover(String chave) {
        preferencias.remove(chave);
    }

    @Override
    public void confirmar() {
        preferencias.flush();
    }
}
