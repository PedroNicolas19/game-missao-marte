package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Direcao;
import br.unifor.missaomarte.dominio.Evento;

import java.util.Collections;
import java.util.List;

/**
 * O que o jogador pode pedir numa partida, sem saber de onde veio o pedido
 * (teclado agora, botões de toque na Fase 6).
 *
 * Cada constante sabe se executar na partida (padrão Command), então a tela não
 * precisa de um switch: ela converte a entrada em uma Acao e chama {@link #executarEm}.
 */
public enum Acao {

    CIMA {
        @Override public List<Evento> executarEm(Partida partida) { return partida.mover(Direcao.CIMA); }
    },
    BAIXO {
        @Override public List<Evento> executarEm(Partida partida) { return partida.mover(Direcao.BAIXO); }
    },
    ESQUERDA {
        @Override public List<Evento> executarEm(Partida partida) { return partida.mover(Direcao.ESQUERDA); }
    },
    DIREITA {
        @Override public List<Evento> executarEm(Partida partida) { return partida.mover(Direcao.DIREITA); }
    },
    EMBARCAR {
        @Override public List<Evento> executarEm(Partida partida) { return partida.embarcar(); }
    },
    /** Aborta a missão. Não é um turno: inimigos não andam e não há eventos. */
    SAIR {
        @Override public List<Evento> executarEm(Partida partida) {
            partida.abortar();
            return Collections.emptyList();
        }
    },
    /** Entrada sem significado no jogo. Não faz nada e não gasta turno. */
    INVALIDA {
        @Override public List<Evento> executarEm(Partida partida) { return Collections.emptyList(); }
    };

    /** Executa a ação e devolve os eventos do turno, na ordem em que aconteceram. */
    public abstract List<Evento> executarEm(Partida partida);

    /** Mover e embarcar são turnos (inimigos andam, colisão é verificada). Sair e inválida não. */
    public boolean consomeTurno() {
        return this != SAIR && this != INVALIDA;
    }
}
