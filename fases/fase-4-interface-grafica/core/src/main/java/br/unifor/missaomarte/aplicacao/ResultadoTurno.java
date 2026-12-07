package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Evento;

import java.util.List;

/**
 * Resultado de uma ação do jogador: os eventos do domínio (de onde saem as
 * mensagens do painel) e as ocorrências (de onde saem sons e efeitos).
 *
 * @param eventos     eventos do domínio, na ordem
 * @param ocorrencias o que a interface deve mostrar ou tocar, na ordem; vazia em
 *                    comando inválido e ao abortar
 */
public record ResultadoTurno(List<Evento> eventos, List<OcorrenciaTurno> ocorrencias) {

    public ResultadoTurno {
        eventos = List.copyOf(eventos);
        ocorrencias = List.copyOf(ocorrencias);
    }

    /** Resultado de uma ação que não é turno (inválida ou sair). */
    static ResultadoTurno vazio() {
        return new ResultadoTurno(List.of(), List.of());
    }

    public boolean contem(OcorrenciaTurno ocorrencia) {
        return ocorrencias.contains(ocorrencia);
    }
}
