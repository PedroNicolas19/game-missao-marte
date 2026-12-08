package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.ResultadoPartida;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Textos do histórico e do ranking global. */
class FormatoDoServidorTest {

    /** O servidor guarda em UTC; na tela aparece o horário local (Fortaleza = UTC-3). */
    @Test
    void dataDoHistoricoNoFusoDoJogador() {
        Instant instante = Instant.parse("2026-12-02T01:30:00Z");
        assertEquals("01/12/2026 22:30", FormatoDoServidor.dataHora(instante, ZoneId.of("America/Fortaleza")));
        assertEquals("02/12/2026 01:30", FormatoDoServidor.dataHora(instante, ZoneOffset.UTC));
    }

    @Test
    void dataAusente() {
        assertEquals("--", FormatoDoServidor.dataHora(null, ZoneOffset.UTC));
    }

    @Test
    void resultadoETempo() {
        assertEquals("Vitória", FormatoDoServidor.resultado(ResultadoPartida.VITORIA));
        assertEquals("Derrota", FormatoDoServidor.resultado(ResultadoPartida.DERROTA));
        assertEquals("42 s", FormatoDoServidor.tempo(42));
    }
}
