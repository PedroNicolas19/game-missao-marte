package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.ResultadoPartida;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Textos das telas de ranking global e histórico. O servidor guarda a data em
 * UTC; aqui ela vira o horário do computador do jogador. Sem libGDX.
 */
final class FormatoDoServidor {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FormatoDoServidor() {
    }

    static String dataHora(Instant instante, ZoneId fuso) {
        return instante == null ? "--" : DATA_HORA.format(instante.atZone(fuso));
    }

    static String resultado(ResultadoPartida resultado) {
        return resultado == ResultadoPartida.VITORIA ? "Vitória" : "Derrota";
    }

    static String tempo(long segundos) {
        return segundos + " s";
    }
}
