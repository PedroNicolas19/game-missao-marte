package br.unifor.missaomarte.servidor.partida;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Persistência das partidas, com a consulta do ranking. */
public interface RepositorioPartidas extends JpaRepository<Partida, Long> {

    /** Histórico de um usuário, da mais recente para a mais antiga (o id desempata partidas no mesmo instante). */
    List<Partida> findByUsuarioIdOrderByDataHoraDescIdDesc(Long usuarioId, Pageable pagina);

    /**
     * Ranking: a melhor vitória de cada jogador, já na ordem final.
     *
     * Uma vitória p entra se NÃO existir (subconsulta) outra vitória q do mesmo
     * jogador que seja melhor que ela. "Melhor" segue a mesma ordem do ranking:
     * mais pontos; no empate, menos tempo; depois, a mais antiga; por fim, o
     * menor id. Como essa ordem nunca empata, sobra exatamente uma partida por
     * jogador. O Pageable limita a 10 linhas.
     */
    @Query("""
            select p from Partida p join fetch p.usuario
            where p.resultado = br.unifor.missaomarte.servidor.partida.Resultado.VITORIA
              and p.pontuacao > 0
              and not exists (
                  select q from Partida q
                  where q.usuario = p.usuario
                    and q.resultado = br.unifor.missaomarte.servidor.partida.Resultado.VITORIA
                    and q.pontuacao > 0
                    and (q.pontuacao > p.pontuacao
                      or (q.pontuacao = p.pontuacao and q.duracaoSegundos < p.duracaoSegundos)
                      or (q.pontuacao = p.pontuacao and q.duracaoSegundos = p.duracaoSegundos
                          and q.dataHora < p.dataHora)
                      or (q.pontuacao = p.pontuacao and q.duracaoSegundos = p.duracaoSegundos
                          and q.dataHora = p.dataHora and q.id < p.id)))
            order by p.pontuacao desc, p.duracaoSegundos asc, p.dataHora asc, p.id asc
            """)
    List<Partida> melhoresVitoriasPorJogador(Pageable limite);
}
