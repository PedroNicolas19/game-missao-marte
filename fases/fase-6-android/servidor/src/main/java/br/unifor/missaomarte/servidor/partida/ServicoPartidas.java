package br.unifor.missaomarte.servidor.partida;

import br.unifor.missaomarte.servidor.usuario.RepositorioUsuarios;
import br.unifor.missaomarte.servidor.usuario.Usuario;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Casos de uso das partidas: registrar e listar o histórico do próprio jogador. */
@Service
public class ServicoPartidas {

    private final RepositorioPartidas partidas;
    private final RepositorioUsuarios usuarios;
    private final Clock relogio;

    public ServicoPartidas(RepositorioPartidas partidas, RepositorioUsuarios usuarios, Clock relogio) {
        this.partidas = partidas;
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    /** @param usuarioId sempre o do token; a data e hora são as do servidor, e não as do cliente */
    @Transactional
    public PartidaResposta registrar(Long usuarioId, PartidaRequisicao requisicao) {
        // Referência sem consultar o banco: o id veio de um token assinado por este servidor.
        Usuario usuario = usuarios.getReferenceById(usuarioId);
        Partida partida = new Partida(usuario, requisicao.dificuldade(), requisicao.resultado(),
                requisicao.pontuacao(), requisicao.duracaoSegundos(), requisicao.movimentos(),
                // Milissegundos bastam e evitam a resposta mostrar mais casas do que o banco guarda.
                relogio.instant().truncatedTo(ChronoUnit.MILLIS));
        return PartidaResposta.de(partidas.save(partida));
    }

    @Transactional(readOnly = true)
    public List<PartidaResposta> historico(Long usuarioId, int pagina, int tamanho) {
        return partidas.findByUsuarioIdOrderByDataHoraDescIdDesc(usuarioId, PageRequest.of(pagina, tamanho))
                .stream()
                .map(PartidaResposta::de)
                .toList();
    }
}
