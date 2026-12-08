package br.unifor.missaomarte.servidor.ranking;

import br.unifor.missaomarte.servidor.partida.Partida;
import br.unifor.missaomarte.servidor.partida.RepositorioPartidas;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** Top 10 global: a melhor vitória de cada jogador (ver {@link RepositorioPartidas#melhoresVitoriasPorJogador}). */
@Service
public class ServicoRankingGlobal {

    public static final int LIMITE = 10;

    private final RepositorioPartidas partidas;

    public ServicoRankingGlobal(RepositorioPartidas partidas) {
        this.partidas = partidas;
    }

    @Transactional(readOnly = true)
    public List<LinhaRanking> top() {
        List<Partida> melhores = partidas.melhoresVitoriasPorJogador(PageRequest.of(0, LIMITE));
        List<LinhaRanking> linhas = new ArrayList<>();
        for (int i = 0; i < melhores.size(); i++) {
            Partida p = melhores.get(i);
            linhas.add(new LinhaRanking(i + 1, p.getUsuario().getNome(), p.getPontuacao(), p.getDificuldade(),
                    p.getDuracaoSegundos(), p.getMovimentos(), p.getDataHora()));
        }
        return linhas;
    }
}
