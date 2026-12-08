package br.unifor.missaomarte.gdx;

import com.badlogic.gdx.Preferences;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Adaptador das Preferences do libGDX. Preferences é uma interface: o teste usa
 * uma implementação em memória, sem janela nem arquivo.
 */
class PreferenciasComoArmazemTest {

    /** Só o necessário de Preferences, guardado num mapa. */
    static final class PreferenciasEmMemoria implements Preferences {
        final Map<String, Object> valores = new HashMap<>();
        int flushes;

        @Override public Preferences putString(String chave, String valor) { valores.put(chave, valor); return this; }
        @Override public String getString(String chave, String padrao) {
            return valores.containsKey(chave) ? (String) valores.get(chave) : padrao;
        }
        @Override public String getString(String chave) { return getString(chave, ""); }
        @Override public boolean contains(String chave) { return valores.containsKey(chave); }
        @Override public void remove(String chave) { valores.remove(chave); }
        @Override public void flush() { flushes++; }
        @Override public void clear() { valores.clear(); }
        @Override public Map<String, ?> get() { return valores; }
        @Override public Preferences put(Map<String, ?> mapa) { valores.putAll(mapa); return this; }
        @Override public Preferences putBoolean(String chave, boolean valor) { valores.put(chave, valor); return this; }
        @Override public Preferences putInteger(String chave, int valor) { valores.put(chave, valor); return this; }
        @Override public Preferences putLong(String chave, long valor) { valores.put(chave, valor); return this; }
        @Override public Preferences putFloat(String chave, float valor) { valores.put(chave, valor); return this; }
        @Override public boolean getBoolean(String chave) { return false; }
        @Override public int getInteger(String chave) { return 0; }
        @Override public long getLong(String chave) { return 0; }
        @Override public float getFloat(String chave) { return 0; }
        @Override public boolean getBoolean(String chave, boolean padrao) { return padrao; }
        @Override public int getInteger(String chave, int padrao) { return padrao; }
        @Override public long getLong(String chave, long padrao) { return padrao; }
        @Override public float getFloat(String chave, float padrao) { return padrao; }
    }

    private final PreferenciasEmMemoria preferencias = new PreferenciasEmMemoria();
    private final PreferenciasComoArmazem armazem = new PreferenciasComoArmazem(preferencias);

    @Test
    void chaveAusenteDevolveNull() {
        assertNull(armazem.ler("servidor.endereco"));
    }

    @Test
    void gravaLeERemove() {
        armazem.gravar("servidor.porta", "8080");
        assertEquals("8080", armazem.ler("servidor.porta"));
        armazem.remover("servidor.porta");
        assertNull(armazem.ler("servidor.porta"));
        assertFalse(preferencias.contains("servidor.porta"));
    }

    @Test
    void confirmarGravaDeFato() {
        armazem.gravar("servidor.https", "true");
        assertEquals(0, preferencias.flushes, "nada é escrito em disco antes de confirmar");
        armazem.confirmar();
        assertEquals(1, preferencias.flushes);
        assertTrue(preferencias.contains("servidor.https"));
    }
}
