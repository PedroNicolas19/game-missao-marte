package br.unifor.missaomarte.gdx.rede;

import br.unifor.missaomarte.aplicacao.servidor.LinhaRankingGlobal;
import br.unifor.missaomarte.aplicacao.servidor.PartidaConcluida;
import br.unifor.missaomarte.aplicacao.servidor.PartidaRegistrada;
import br.unifor.missaomarte.aplicacao.servidor.ResultadoPartida;
import br.unifor.missaomarte.aplicacao.servidor.Sessao;
import br.unifor.missaomarte.dominio.Dificuldade;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Converte objetos em JSON e JSON em objetos, nos dois sentidos da conversa com
 * o servidor. Usa só o JsonWriter e o JsonReader do libGDX, que são Java puro:
 * nada de rede nem de OpenGL, então é testada sem janela.
 *
 * O JSON enviado é sempre montado pelo JsonWriter, que escapa aspas e barras.
 * Montar por concatenação ("{\"senha\":\"" + senha + "\"}") quebraria com uma
 * senha como a"b\c e deixaria o jogador injetar campos no corpo.
 */
public final class JsonDoServidor {

    /** Lida quando a resposta não tem o formato esperado. */
    public static final class RespostaInvalidaException extends RuntimeException {
        RespostaInvalidaException(String mensagem) {
            super(mensagem);
        }
    }

    private JsonDoServidor() {
    }

    // ------------------------------------------------------------ objeto -> texto

    public static String credenciais(String nome, String senha) {
        StringWriter texto = new StringWriter();
        try (JsonWriter json = novoEscritor(texto)) {
            json.object().set("nome", nome).set("senha", senha).pop();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return texto.toString();
    }

    public static String partida(PartidaConcluida partida) {
        StringWriter texto = new StringWriter();
        try (JsonWriter json = novoEscritor(texto)) {
            json.object()
                    .set("dificuldade", partida.dificuldade().name())
                    .set("resultado", partida.resultado().name())
                    .set("pontuacao", partida.pontuacao())
                    .set("duracaoSegundos", partida.duracaoSegundos())
                    .set("movimentos", partida.movimentos())
                    .pop();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return texto.toString();
    }

    private static JsonWriter novoEscritor(StringWriter destino) {
        JsonWriter json = new JsonWriter(destino);
        // "json" = JSON padrão: nomes e textos sempre entre aspas (o libGDX também tem formatos mais soltos).
        json.setOutputType(JsonWriter.OutputType.json);
        return json;
    }

    // ------------------------------------------------------------ texto -> objeto

    /** Resposta do login. @throws RespostaInvalidaException se faltar o token */
    public static Sessao lerSessao(String corpo, String nomeDigitado) {
        JsonValue raiz = ler(corpo);
        String token = raiz.getString("token", null);
        if (vazio(token)) {
            throw new RespostaInvalidaException("O servidor não devolveu o token.");
        }
        return new Sessao(raiz.getString("nome", nomeDigitado), token);
    }

    /** Resposta do cadastro: o nome como ficou cadastrado. */
    public static String lerNomeCadastrado(String corpo, String nomeDigitado) {
        return ler(corpo).getString("nome", nomeDigitado);
    }

    /** Resposta do GET /api/saude: o valor de "status" (o servidor responde "ok"). */
    public static String lerSaude(String corpo) {
        String status = ler(corpo).getString("status", null);
        if (vazio(status)) {
            throw new RespostaInvalidaException("O servidor não informou o status.");
        }
        return status;
    }

    public static PartidaRegistrada lerPartida(String corpo) {
        return partidaDe(ler(corpo));
    }

    public static List<PartidaRegistrada> lerHistorico(String corpo) {
        List<PartidaRegistrada> partidas = new ArrayList<>();
        for (JsonValue item : lista(corpo)) {
            partidas.add(partidaDe(item));
        }
        return partidas;
    }

    public static List<LinhaRankingGlobal> lerRanking(String corpo) {
        List<LinhaRankingGlobal> linhas = new ArrayList<>();
        for (JsonValue item : lista(corpo)) {
            linhas.add(new LinhaRankingGlobal(
                    item.getInt("posicao"),
                    item.getString("nome"),
                    item.getInt("pontuacao"),
                    Dificuldade.valueOf(item.getString("dificuldade")),
                    item.getLong("duracaoSegundos"),
                    item.getInt("movimentos", 0)));
        }
        return linhas;
    }

    private static PartidaRegistrada partidaDe(JsonValue item) {
        String dataHora = item.getString("dataHora", null);
        return new PartidaRegistrada(
                Dificuldade.valueOf(item.getString("dificuldade")),
                ResultadoPartida.valueOf(item.getString("resultado")),
                item.getInt("pontuacao"),
                item.getLong("duracaoSegundos"),
                item.getInt("movimentos"),
                dataHora == null ? null : Instant.parse(dataHora));
    }

    private static JsonValue lista(String corpo) {
        JsonValue raiz = ler(corpo);
        if (!raiz.isArray()) {
            throw new RespostaInvalidaException("Era esperada uma lista.");
        }
        return raiz;
    }

    private static JsonValue ler(String corpo) {
        if (vazio(corpo)) {
            throw new RespostaInvalidaException("Resposta vazia.");
        }
        try {
            JsonValue raiz = new JsonReader().parse(corpo);
            if (raiz == null) {
                throw new RespostaInvalidaException("Resposta vazia.");
            }
            return raiz;
        } catch (RuntimeException e) {
            if (e instanceof RespostaInvalidaException) {
                throw e;
            }
            throw new RespostaInvalidaException("A resposta não é um JSON válido.");
        }
    }

    // ------------------------------------------------------------ erros

    /**
     * Texto mostrado ao jogador para uma resposta de erro. Vem do ProblemDetail
     * do servidor: primeiro erro de campo, senão o "detail"; se o corpo não for
     * um ProblemDetail (por exemplo, uma página HTML de um proxy), um texto padrão
     * pelo código HTTP. O corpo bruto nunca é mostrado.
     */
    public static String mensagemDeErro(int status, String corpo) {
        String doServidor = mensagemDoProblemDetail(corpo);
        return doServidor != null ? doServidor : mensagemPadrao(status);
    }

    static String mensagemPadrao(int status) {
        if (status == 400) {
            return "Dados inválidos.";
        }
        if (status == 401) {
            return "Sessão expirada. Entre novamente.";
        }
        if (status == 403) {
            return "Acesso negado.";
        }
        if (status == 404) {
            return "Serviço não encontrado no servidor.";
        }
        if (status == 409) {
            return "Esse nome já está em uso.";
        }
        if (status >= 500) {
            return "O servidor está com problemas. Tente novamente mais tarde.";
        }
        return "Resposta inesperada do servidor (código " + status + ").";
    }

    private static String mensagemDoProblemDetail(String corpo) {
        JsonValue raiz;
        try {
            raiz = ler(corpo);
        } catch (RespostaInvalidaException e) {
            return null;
        }
        if (!raiz.isObject()) {
            return null;
        }
        JsonValue erros = raiz.get("erros");
        if (erros != null && erros.isArray() && erros.size > 0) {
            String mensagem = erros.get(0).getString("mensagem", null);
            if (!vazio(mensagem)) {
                return mensagem;
            }
        }
        String detalhe = raiz.getString("detail", null);
        return vazio(detalhe) ? null : detalhe;
    }

    /**
     * Nulo, vazio ou só espaços. Faz o papel do String.isBlank(), que é do Java 11
     * e não existe no Android 8 (API 26), o mínimo do jogo.
     */
    static boolean vazio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }
}
