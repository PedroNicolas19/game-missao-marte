package br.unifor.missaomarte.aplicacao;

import br.unifor.missaomarte.dominio.Dificuldade;
import br.unifor.missaomarte.dominio.Direcao;
import br.unifor.missaomarte.dominio.Evento;
import br.unifor.missaomarte.dominio.Missao;
import br.unifor.missaomarte.dominio.Posicao;
import br.unifor.missaomarte.dominio.Ranking;
import br.unifor.missaomarte.dominio.RegistroRanking;
import br.unifor.missaomarte.dominio.StatusMissao;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Coordena uma partida (GRASP Controller): repassa as ações do jogador para a
 * missão, mede o tempo e, quando a missão é cumprida, registra o resultado no ranking.
 */
public class Partida {

    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String piloto;
    private final Dificuldade dificuldade;
    private final ModoDeJogo modo;
    private final Missao missao;
    private final ServicoRanking servicoRanking;
    private final Clock relogio;
    private final Instant inicio;
    /** Instante em que a missão terminou (cumprida, fracassada ou abortada); null enquanto está em andamento. */
    private Instant fim;

    /** Partida no modo clássico, como nas fases anteriores. */
    public Partida(String piloto, Dificuldade dificuldade, Missao missao,
                   ServicoRanking servicoRanking, Clock relogio) {
        this(piloto, dificuldade, ModoDeJogo.CLASSICO, missao, servicoRanking, relogio);
    }

    public Partida(String piloto, Dificuldade dificuldade, ModoDeJogo modo, Missao missao,
                   ServicoRanking servicoRanking, Clock relogio) {
        this.piloto = piloto;
        this.dificuldade = dificuldade;
        this.modo = modo;
        this.missao = missao;
        this.servicoRanking = servicoRanking;
        this.relogio = relogio;
        this.inicio = relogio.instant();
    }

    public List<Evento> mover(Direcao direcao) {
        List<Evento> eventos = missao.mover(direcao);
        registrarFimSeTerminou();
        return eventos;
    }

    public List<Evento> embarcar() {
        List<Evento> eventos = missao.embarcar();
        registrarFimSeTerminou();
        return eventos;
    }

    public void abortar() {
        missao.abortar();
        registrarFimSeTerminou();
    }

    /**
     * Executa uma ação e informa, além dos eventos do domínio, o que a interface
     * deve mostrar ou tocar. Só registra o que a regra já decidiu: comando
     * inválido e sair não geram ocorrências.
     */
    public ResultadoTurno executar(Acao acao) {
        Posicao antes = missao.getNave().getPosicao();
        List<Evento> eventos = acao.executarEm(this);
        if (!acao.consomeTurno()) {
            return ResultadoTurno.vazio();
        }
        boolean naveMoveu = !missao.getNave().getPosicao().equals(antes);
        return new ResultadoTurno(eventos, OcorrenciaTurno.traduzir(eventos, naveMoveu));
    }

    /**
     * Tempo de jogo em segundos. Para de correr quando a missão termina, para o
     * HUD e o resumo do ranking mostrarem o mesmo tempo que foi gravado.
     */
    public long getDuracaoSegundos() {
        Instant ate = fim != null ? fim : relogio.instant();
        // getSeconds (Java 8) e não toSeconds (Java 9, API 31 no Android): mesmo valor aqui.
        return Duration.between(inicio, ate).getSeconds();
    }

    private void registrarFimSeTerminou() {
        if (fim == null && !missao.isEmAndamento()) {
            fim = relogio.instant();
        }
    }

    /**
     * Fecha uma missão cumprida: calcula as estatísticas, guarda o recorde
     * anterior e tenta colocar o piloto no ranking.
     */
    public ResumoPartida concluir() {
        if (missao.getStatus() != StatusMissao.CUMPRIDA) {
            throw new IllegalStateException("Só é possível concluir uma missão cumprida.");
        }
        long tempoSegundos = getDuracaoSegundos();
        int resgatados = missao.getNave().getQuantidadeABordo();

        Ranking rankingAnterior = servicoRanking.consultar();
        RegistroRanking registro = new RegistroRanking(piloto, missao.getPontos(), dificuldade,
                resgatados, agoraFormatado(), tempoSegundos);
        ResultadoRegistro resultado = servicoRanking.registrar(registro);

        return new ResumoPartida(missao.getPontos(), missao.getMovimentos(), tempoSegundos,
                resgatados, rankingAnterior.getRecorde().orElse(null), resultado);
    }

    private String agoraFormatado() {
        return LocalDateTime.now(relogio).format(FORMATO_DATA_HORA);
    }

    public String getPiloto() { return piloto; }
    public Dificuldade getDificuldade() { return dificuldade; }
    public ModoDeJogo getModo() { return modo; }
    public Missao getMissao() { return missao; }
}
