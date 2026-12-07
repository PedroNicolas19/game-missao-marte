package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Evento;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.Professor;
import br.unifor.missaomarte.dominio.TipoEvento;
import org.junit.jupiter.api.Test;

import java.util.List;

import static br.unifor.missaomarte.DadosDeTeste.missaoVazia;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MensagensDoTurnoTest {

    private final Missao missao = missaoVazia(5, 20);

    @Test
    void umaMensagemPorEventoNaMesmaOrdem() {
        List<Evento> eventos = List.of(
                Evento.embarque(new Professor("Dr. Silva", new Posicao(1, 1))),
                Evento.colisao(2));

        List<String> mensagens = MensagensDoTurno.de(eventos, missao);

        assertEquals(List.of("Dr. Silva embarcou! +10 pontos", "Colisão! Vidas restantes: 2"), mensagens);
    }

    @Test
    void retornoAPlataformaMostraAPosicao() {
        List<String> mensagens = MensagensDoTurno.de(List.of(Evento.de(TipoEvento.RETORNE_A_PLATAFORMA)), missao);

        assertTrue(mensagens.get(0).endsWith("(0,0)"));
    }

    @Test
    void todoTipoDeEventoTemMensagem() {
        for (TipoEvento tipo : TipoEvento.values()) {
            Evento evento = tipo == TipoEvento.PASSAGEIRO_EMBARCADO
                    ? Evento.embarque(new Professor("Dr. Lima", Posicao.ORIGEM))
                    : new Evento(tipo, null, 1);
            assertEquals(1, MensagensDoTurno.de(List.of(evento), missao).size(), tipo.name());
        }
    }

    @Test
    void turnoSemEventosNaoTemMensagem() {
        assertTrue(MensagensDoTurno.de(List.of(), missao).isEmpty());
    }
}
