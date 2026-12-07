package br.unifor.missaomarte.gdx;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TremorTest {

    private final Tremor tremor = new Tremor(new Random(1));

    @Test
    void comecaForteDecaiETerminaEmZero() {
        tremor.iniciar(10f, 0.5f);
        assertEquals(10f, tremor.amplitude(), 1e-4f, "começa na intensidade total");

        tremor.atualizar(0.25f);
        assertEquals(5f, tremor.amplitude(), 1e-4f, "metade do tempo, metade da força");

        tremor.atualizar(0.5f);
        assertEquals(0f, tremor.amplitude(), "termina em zero");
        assertFalse(tremor.isAtivo());
        assertEquals(0f, tremor.deslocamentoX());
    }

    @Test
    void deslocamentoNuncaPassaDaAmplitude() {
        tremor.iniciar(8f, 1f);
        for (int i = 0; i < 100; i++) {
            assertTrue(Math.abs(tremor.deslocamentoX()) <= 8f);
            assertTrue(Math.abs(tremor.deslocamentoY()) <= 8f);
        }
    }

    @Test
    void temporizadorContaAteZero() {
        Temporizador flash = new Temporizador();
        flash.iniciar(0.4f);
        assertEquals(1f, flash.fracaoRestante(), 1e-4f);

        flash.atualizar(0.1f);
        assertEquals(0.75f, flash.fracaoRestante(), 1e-4f);

        flash.atualizar(1f);
        assertFalse(flash.isAtivo());
        assertEquals(0f, flash.fracaoRestante());
    }
}
