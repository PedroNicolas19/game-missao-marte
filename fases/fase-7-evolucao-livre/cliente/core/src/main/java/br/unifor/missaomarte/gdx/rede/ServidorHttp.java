package br.unifor.missaomarte.gdx.rede;

import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoDoServidor;
import br.unifor.missaomarte.aplicacao.servidor.LinhaRankingGlobal;
import br.unifor.missaomarte.aplicacao.servidor.PartidaConcluida;
import br.unifor.missaomarte.aplicacao.servidor.PartidaRegistrada;
import br.unifor.missaomarte.aplicacao.servidor.Resposta;
import br.unifor.missaomarte.aplicacao.servidor.Retorno;
import br.unifor.missaomarte.aplicacao.servidor.ServidorDoJogo;
import br.unifor.missaomarte.aplicacao.servidor.Sessao;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.HttpRequestBuilder;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Adaptador HTTP da porta {@link ServidorDoJogo}, com o Gdx.net do libGDX.
 *
 * O Gdx.net.sendHttpRequest não bloqueia: ele volta na hora, e a resposta chega
 * depois, em OUTRA thread, no HttpResponseListener. Como as telas só podem ser
 * alteradas na thread de desenho, todo resultado (sucesso, erro, falha de conexão
 * ou cancelamento) é repassado com Gdx.app.postRunnable, que o executa no
 * próximo quadro.
 *
 * O endereço do servidor não é fixo: a cada requisição o adaptador pergunta ao
 * Supplier qual é o servidor em uso (Fase 6). Assim, quando o jogador salva outro
 * endereço na tela de configuração, a próxima chamada já vai para ele, sem
 * recriar o adaptador.
 *
 * O token nunca é registrado no log.
 */
public class ServidorHttp implements ServidorDoJogo {

    /** Tempo máximo de espera, em milissegundos, para conectar e para receber a resposta. */
    static final int TEMPO_LIMITE_MS = 5000;
    static final String SEM_CONEXAO = "Não foi possível conectar ao servidor.";

    private static final String TAG = "ServidorHttp";

    private final Supplier<ConfiguracaoDoServidor> servidorEmUso;

    /** @param servidorEmUso consultado a cada requisição (no jogo, EnderecoDoServidor::atual) */
    public ServidorHttp(Supplier<ConfiguracaoDoServidor> servidorEmUso) {
        this.servidorEmUso = servidorEmUso;
    }

    /** Servidor fixo, por exemplo http://localhost:8080. @throws ConfiguracaoInvalidaException se a URL é inválida */
    public ServidorHttp(String url) {
        this(fixo(ConfiguracaoDoServidor.deUrl(url)));
    }

    private static Supplier<ConfiguracaoDoServidor> fixo(ConfiguracaoDoServidor configuracao) {
        return () -> configuracao;
    }

    /** Endereço base do servidor em uso agora, sem barra no fim. */
    public String getEnderecoBase() {
        return servidorEmUso.get().url();
    }

    @Override
    public void cadastrar(String nome, String senha, Retorno<String> retorno) {
        enviar(Net.HttpMethods.POST, "/api/usuarios", null, JsonDoServidor.credenciais(nome, senha),
                false, corpo -> JsonDoServidor.lerNomeCadastrado(corpo, nome), retorno);
    }

    /** No login, 401 é "usuário ou senha inválidos", e não sessão expirada: por isso protegida = false. */
    @Override
    public void entrar(String nome, String senha, Retorno<Sessao> retorno) {
        enviar(Net.HttpMethods.POST, "/api/auth/login", null, JsonDoServidor.credenciais(nome, senha),
                false, corpo -> JsonDoServidor.lerSessao(corpo, nome), retorno);
    }

    @Override
    public void enviarPartida(Sessao sessao, PartidaConcluida partida, Retorno<PartidaRegistrada> retorno) {
        enviar(Net.HttpMethods.POST, "/api/partidas", sessao, JsonDoServidor.partida(partida),
                true, JsonDoServidor::lerPartida, retorno);
    }

    @Override
    public void carregarRanking(Sessao sessao, Retorno<List<LinhaRankingGlobal>> retorno) {
        enviar(Net.HttpMethods.GET, "/api/ranking", sessao, null, true, JsonDoServidor::lerRanking, retorno);
    }

    @Override
    public void carregarHistorico(Sessao sessao, int quantidade, Retorno<List<PartidaRegistrada>> retorno) {
        enviar(Net.HttpMethods.GET, "/api/partidas/minhas?pagina=0&tamanho=" + quantidade, sessao, null,
                true, JsonDoServidor::lerHistorico, retorno);
    }

    /** Rota pública: não leva token. O endereço é o digitado na tela, e não o servidor em uso. */
    @Override
    public void verificarSaude(ConfiguracaoDoServidor alvo, Retorno<String> retorno) {
        enviar(alvo.url(), Net.HttpMethods.GET, "/api/saude", null, null, false, JsonDoServidor::lerSaude, retorno);
    }

    private <T> void enviar(String metodo, String rota, Sessao sessao, String corpo, boolean protegida,
                            Function<String, T> conversor, Retorno<T> retorno) {
        enviar(getEnderecoBase(), metodo, rota, sessao, corpo, protegida, conversor, retorno);
    }

    private <T> void enviar(String base, String metodo, String rota, Sessao sessao, String corpo, boolean protegida,
                            Function<String, T> conversor, Retorno<T> retorno) {
        HttpRequestBuilder construtor = new HttpRequestBuilder()
                .newRequest()
                .method(metodo)
                .url(base + rota)
                .timeout(TEMPO_LIMITE_MS)
                .header("Accept", "application/json");
        if (sessao != null) {
            construtor.header("Authorization", "Bearer " + sessao.token());
        }
        if (corpo != null) {
            // Sem o Content-Type, o servidor não sabe que o corpo é JSON e responde 415.
            construtor.header("Content-Type", "application/json; charset=utf-8").content(corpo);
        }
        Net.HttpRequest requisicao = construtor.build();
        Gdx.app.log(TAG, metodo + " " + base + rota);

        Gdx.net.sendHttpRequest(requisicao, new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse resposta) {
                // Esta thread não é a de desenho: o corpo é lido aqui, e a tela só é avisada pelo postRunnable.
                int status = resposta.getStatus().getStatusCode();
                String texto = resposta.getResultAsString();
                Gdx.app.log(TAG, metodo + " " + rota + " -> " + status);
                entregar(retorno, converter(status, texto, protegida, conversor));
            }

            @Override
            public void failed(Throwable erro) {
                Gdx.app.log(TAG, metodo + " " + rota + " falhou: " + erro.getClass().getSimpleName());
                entregar(retorno, Resposta.erro(SEM_CONEXAO));
            }

            @Override
            public void cancelled() {
                entregar(retorno, Resposta.erro("A requisição foi cancelada."));
            }
        });
    }

    /** Traduz status + corpo em Resposta. Separado do envio para ser testado sem rede. */
    static <T> Resposta<T> converter(int status, String corpo, boolean protegida, Function<String, T> conversor) {
        if (status < 100) {
            // Com o servidor desligado, o Gdx.net do desktop (1.12.1) nem sempre chama failed():
            // às vezes entrega uma "resposta" com status -1. As duas formas viram a mesma mensagem.
            return Resposta.erro(SEM_CONEXAO);
        }
        if (status >= 200 && status < 300) {
            try {
                return Resposta.sucesso(conversor.apply(corpo));
            } catch (RuntimeException e) {
                return Resposta.erro("Resposta inesperada do servidor.");
            }
        }
        String mensagem = JsonDoServidor.mensagemDeErro(status, corpo);
        if (status == 401 && protegida) {
            return Resposta.naoAutorizado("Sua sessão expirou. Entre novamente.");
        }
        return Resposta.erro(mensagem);
    }

    private static <T> void entregar(Retorno<T> retorno, Resposta<T> resposta) {
        Gdx.app.postRunnable(() -> retorno.receber(resposta));
    }
}
