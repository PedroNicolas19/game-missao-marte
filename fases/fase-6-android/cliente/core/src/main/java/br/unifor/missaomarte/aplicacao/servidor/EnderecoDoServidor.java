package br.unifor.missaomarte.aplicacao.servidor;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * O servidor em uso agora. Precedência:
 * <ol>
 *   <li>o valor salvo pelo jogador na tela de configuração;</li>
 *   <li>o padrão informado pelo lançador (-Dmissaomarte.servidor no desktop,
 *       -PservidorPadrao no build do Android);</li>
 *   <li>{@link ConfiguracaoDoServidor#LOCAL} (http://localhost:8080).</li>
 * </ol>
 *
 * O armazém chega por um Supplier e só é aberto na primeira leitura, porque as
 * Preferences do libGDX não existem antes do create() do jogo (o lançador monta
 * este objeto antes disso). Valor salvo inválido é ignorado. O adaptador HTTP
 * pergunta o endereço a cada requisição, então a troca vale na hora, sem
 * recriar nada.
 */
public final class EnderecoDoServidor {

    static final String CHAVE_ENDERECO = "servidor.endereco";
    static final String CHAVE_PORTA = "servidor.porta";
    static final String CHAVE_HTTPS = "servidor.https";

    private final ConfiguracaoDoServidor padrao;
    private final Supplier<ArmazemDeTexto> fonteDoArmazem;
    private ArmazemDeTexto armazem;
    /** null até a primeira leitura. */
    private ConfiguracaoDoServidor atual;

    public EnderecoDoServidor(ConfiguracaoDoServidor padrao, Supplier<ArmazemDeTexto> fonteDoArmazem) {
        this.padrao = Objects.requireNonNull(padrao, "padrao");
        this.fonteDoArmazem = Objects.requireNonNull(fonteDoArmazem, "fonteDoArmazem");
    }

    /**
     * Escolhe o padrão do lançador: a URL informada, se for válida; senão,
     * http://localhost:8080. Nunca lança exceção.
     *
     * @param aviso recebe a mensagem quando a URL informada é recusada
     */
    public static ConfiguracaoDoServidor padraoDoLancador(String url, Consumer<String> aviso) {
        if (url == null || url.trim().isEmpty()) {
            return ConfiguracaoDoServidor.LOCAL;
        }
        try {
            return ConfiguracaoDoServidor.deUrl(url);
        } catch (ConfiguracaoInvalidaException e) {
            aviso.accept("servidor padrão recusado (" + e.getMessage() + "); usando " + ConfiguracaoDoServidor.LOCAL);
            return ConfiguracaoDoServidor.LOCAL;
        }
    }

    public ConfiguracaoDoServidor atual() {
        if (atual == null) {
            ConfiguracaoDoServidor salva = lerSalva();
            atual = salva != null ? salva : padrao;
        }
        return atual;
    }

    public ConfiguracaoDoServidor getPadrao() {
        return padrao;
    }

    /** O jogador salvou um endereço diferente do padrão. */
    public boolean isPersonalizado() {
        return !atual().equals(padrao);
    }

    /** Grava só endereço, porta e HTTPS, e passa a usar o novo endereço na hora. */
    public void salvar(ConfiguracaoDoServidor nova) {
        Objects.requireNonNull(nova, "nova");
        ArmazemDeTexto destino = armazem();
        destino.gravar(CHAVE_ENDERECO, nova.endereco());
        destino.gravar(CHAVE_PORTA, Integer.toString(nova.porta()));
        destino.gravar(CHAVE_HTTPS, Boolean.toString(nova.https()));
        destino.confirmar();
        atual = nova;
    }

    /** Apaga o valor salvo e volta ao padrão do lançador. */
    public void restaurarPadrao() {
        ArmazemDeTexto destino = armazem();
        destino.remover(CHAVE_ENDERECO);
        destino.remover(CHAVE_PORTA);
        destino.remover(CHAVE_HTTPS);
        destino.confirmar();
        atual = padrao;
    }

    private ConfiguracaoDoServidor lerSalva() {
        ArmazemDeTexto origem = armazem();
        String endereco = origem.ler(CHAVE_ENDERECO);
        String porta = origem.ler(CHAVE_PORTA);
        String https = origem.ler(CHAVE_HTTPS);
        if (endereco == null || porta == null) {
            return null;
        }
        try {
            return new ConfiguracaoDoServidor(endereco, ConfiguracaoDoServidor.lerPorta(porta),
                    "true".equals(https));
        } catch (ConfiguracaoInvalidaException e) {
            return null; // arquivo editado à mão ou corrompido: vale o padrão
        }
    }

    private ArmazemDeTexto armazem() {
        if (armazem == null) {
            armazem = Objects.requireNonNull(fonteDoArmazem.get(), "armazém");
        }
        return armazem;
    }
}
