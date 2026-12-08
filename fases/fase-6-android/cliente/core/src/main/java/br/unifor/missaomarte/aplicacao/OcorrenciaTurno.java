package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Evento;

import java.util.ArrayList;
import java.util.List;

/**
 * O que a interface precisa saber de um turno para reagir com som e efeito, sem
 * interpretar texto nem decidir regra (padrão Domain Event, visto pela aplicação).
 *
 * O domínio já devolve {@link Evento}s, mas eles descrevem a regra (nave cheia,
 * retorne à plataforma...) e não dizem se a nave andou. A tradução fica aqui, na
 * aplicação, para o domínio continuar idêntico ao da Fase 3.
 */
public enum OcorrenciaTurno {
    MOVIMENTO,
    EMBARQUE,
    /** Na nossa regra, todos os passageiros desembarcam juntos ao acoplar na plataforma. */
    ENTREGA,
    COLISAO,
    VITORIA,
    DERROTA;

    /**
     * Traduz os eventos de um turno, na ordem em que aconteceram.
     *
     * @param eventos   eventos devolvidos pela missão
     * @param naveMoveu se a posição da nave mudou neste turno
     */
    static List<OcorrenciaTurno> traduzir(List<Evento> eventos, boolean naveMoveu) {
        List<OcorrenciaTurno> ocorrencias = new ArrayList<>();
        if (naveMoveu) {
            ocorrencias.add(MOVIMENTO);
        }
        for (Evento evento : eventos) {
            switch (evento.tipo()) {
                case PASSAGEIRO_EMBARCADO:
                    ocorrencias.add(EMBARQUE);
                    break;
                case COLISAO:
                    ocorrencias.add(COLISAO);
                    break;
                case NAVE_DESTRUIDA:
                    // A nave só é destruída por uma colisão: a tela mostra a explosão e o fim.
                    ocorrencias.add(COLISAO);
                    adicionarSemRepetir(ocorrencias, DERROTA);
                    break;
                case PONTUACAO_ZERADA:
                    adicionarSemRepetir(ocorrencias, DERROTA);
                    break;
                case MISSAO_CUMPRIDA:
                    ocorrencias.add(ENTREGA);
                    ocorrencias.add(VITORIA);
                    break;
                default:
                    // NENHUM_PASSAGEIRO, NAVE_CHEIA e RETORNE_A_PLATAFORMA só viram mensagem.
                    break;
            }
        }
        return ocorrencias;
    }

    private static void adicionarSemRepetir(List<OcorrenciaTurno> ocorrencias, OcorrenciaTurno ocorrencia) {
        if (!ocorrencias.contains(ocorrencia)) {
            ocorrencias.add(ocorrencia);
        }
    }
}
