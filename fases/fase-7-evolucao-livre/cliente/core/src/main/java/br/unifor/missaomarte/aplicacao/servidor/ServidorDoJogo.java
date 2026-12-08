package br.unifor.missaomarte.aplicacao.servidor;

import java.util.List;

/**
 * Porta (padrão Port and Adapter) para o servidor de ranking. A aplicação e as
 * telas só conhecem esta interface; quem fala HTTP é o adaptador ServidorHttp, no
 * pacote gdx. Assim nada aqui depende de rede nem do libGDX.
 *
 * Todas as operações são assíncronas: retornam na hora e entregam o resultado
 * depois, pelo {@link Retorno}, na thread de desenho do jogo.
 */
public interface ServidorDoJogo {

    /** Cria a conta. Sucesso traz o nome como ficou cadastrado. */
    void cadastrar(String nome, String senha, Retorno<String> retorno);

    /** Entra na conta. Sucesso traz a sessão (nome + token), que fica só na memória. */
    void entrar(String nome, String senha, Retorno<Sessao> retorno);

    void enviarPartida(Sessao sessao, PartidaConcluida partida, Retorno<PartidaRegistrada> retorno);

    void carregarRanking(Sessao sessao, Retorno<List<LinhaRankingGlobal>> retorno);

    /** As últimas {@code quantidade} partidas do jogador da sessão, da mais recente para a mais antiga. */
    void carregarHistorico(Sessao sessao, int quantidade, Retorno<List<PartidaRegistrada>> retorno);

    /**
     * GET /api/saude em {@code alvo}, e não no servidor em uso: a tela de
     * configuração testa o endereço digitado antes de salvar. Sucesso traz o
     * status informado pelo servidor ("ok").
     */
    void verificarSaude(ConfiguracaoDoServidor alvo, Retorno<String> retorno);
}
