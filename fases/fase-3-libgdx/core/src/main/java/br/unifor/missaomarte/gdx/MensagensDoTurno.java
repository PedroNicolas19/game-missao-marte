package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.dominio.Evento;
import br.unifor.missaomarte.dominio.Missao;

import java.util.ArrayList;
import java.util.List;

/**
 * Transforma os eventos de um turno nos textos do painel. É o mesmo papel que a
 * TelaPartida do console fazia com System.out, separado aqui para ser testado sem janela.
 */
final class MensagensDoTurno {

    private MensagensDoTurno() {
    }

    static List<String> de(List<Evento> eventos, Missao missao) {
        List<String> mensagens = new ArrayList<>();
        for (Evento evento : eventos) {
            switch (evento.tipo()) {
                case NENHUM_PASSAGEIRO:
                    mensagens.add("Nenhum passageiro nesta posição.");
                    break;
                case PASSAGEIRO_EMBARCADO:
                    mensagens.add(evento.passageiro().getNome() + " embarcou! +" + evento.valor() + " pontos");
                    break;
                case NAVE_CHEIA:
                    mensagens.add("Nave cheia! Não há espaço a bordo.");
                    break;
                case COLISAO:
                    mensagens.add("Colisão! Vidas restantes: " + evento.valor());
                    break;
                case NAVE_DESTRUIDA:
                    mensagens.add("A nave foi destruída.");
                    break;
                case PONTUACAO_ZERADA:
                    mensagens.add("Combustível/pontuação zerada!");
                    break;
                case RETORNE_A_PLATAFORMA:
                    mensagens.add("Todos a bordo! Volte à plataforma L em " + missao.getMapa().getPlataforma());
                    break;
                case MISSAO_CUMPRIDA:
                    mensagens.add("Nave acoplada à plataforma. Missão cumprida!");
                    break;
            }
        }
        return mensagens;
    }
}
