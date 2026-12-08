package br.unifor.missaomarte.gdx;

import br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoDoServidor;

/**
 * Estado do formulário "Servidor de ranking", sem libGDX (testável sem janela):
 * endereço, porta, HTTPS, qual campo está ativo e os caracteres aceitos.
 *
 * O formulário só filtra a digitação. Quem decide se o conjunto é válido é a
 * {@link ConfiguracaoDoServidor}, em {@link #montar()}: o mesmo objeto de valor
 * que o resto do jogo usa, então a regra não fica repetida.
 */
final class FormularioDeServidor {

    enum Campo { ENDERECO, PORTA, HTTPS }

    static final int PORTA_MAXIMO_DIGITOS = 5;

    private final StringBuilder endereco = new StringBuilder();
    private final StringBuilder porta = new StringBuilder();
    private boolean https;
    private Campo campoAtivo = Campo.ENDERECO;

    /** Preenche os campos com uma configuração (a que está em uso, ou o padrão). */
    void preencherCom(ConfiguracaoDoServidor configuracao) {
        endereco.setLength(0);
        endereco.append(configuracao.endereco());
        porta.setLength(0);
        porta.append(configuracao.porta());
        https = configuracao.https();
    }

    /** @return true se o caractere entrou no campo ativo */
    boolean digitar(char caractere) {
        switch (campoAtivo) {
            case ENDERECO:
                if (endereco.length() >= ConfiguracaoDoServidor.ENDERECO_MAXIMO || !caractereDeEndereco(caractere)) {
                    return false;
                }
                endereco.append(caractere);
                return true;
            case PORTA:
                if (porta.length() >= PORTA_MAXIMO_DIGITOS || caractere < '0' || caractere > '9') {
                    return false;
                }
                porta.append(caractere);
                return true;
            default:
                return false; // HTTPS é sim/não: muda com alternarHttps()
        }
    }

    /** Letras, números, ponto e hífen: o que um IP ou nome de máquina pode ter. Barra, @, : e espaço ficam de fora. */
    static boolean caractereDeEndereco(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '.' || c == '-';
    }

    /**
     * Troca o texto do campo pelo que veio da caixa de texto nativa, com as
     * mesmas regras da digitação (caractere inválido e excesso são descartados).
     *
     * @return quantos caracteres entraram
     */
    int definirTexto(Campo campo, String texto) {
        if (campo == Campo.HTTPS) {
            return 0;
        }
        Campo anterior = campoAtivo;
        campoAtivo = campo;
        (campo == Campo.ENDERECO ? endereco : porta).setLength(0);
        int aceitos = 0;
        if (texto != null) {
            for (int i = 0; i < texto.length(); i++) {
                if (digitar(texto.charAt(i))) {
                    aceitos++;
                }
            }
        }
        campoAtivo = anterior;
        return aceitos;
    }

    void apagar() {
        StringBuilder campo = campoAtivo == Campo.ENDERECO ? endereco : campoAtivo == Campo.PORTA ? porta : null;
        if (campo != null && campo.length() > 0) {
            campo.deleteCharAt(campo.length() - 1);
        }
    }

    void proximoCampo() {
        campoAtivo = Campo.values()[(campoAtivo.ordinal() + 1) % Campo.values().length];
    }

    void campoAnterior() {
        int total = Campo.values().length;
        campoAtivo = Campo.values()[(campoAtivo.ordinal() + total - 1) % total];
    }

    void selecionar(Campo campo) {
        campoAtivo = campo;
    }

    void alternarHttps() {
        https = !https;
    }

    /**
     * @return a configuração digitada
     * @throws br.unifor.missaomarte.aplicacao.servidor.ConfiguracaoInvalidaException com a mensagem para a tela
     */
    ConfiguracaoDoServidor montar() {
        return new ConfiguracaoDoServidor(endereco.toString(), ConfiguracaoDoServidor.lerPorta(porta.toString()), https);
    }

    String getEndereco() { return endereco.toString(); }
    String getPorta() { return porta.toString(); }
    boolean isHttps() { return https; }
    Campo getCampoAtivo() { return campoAtivo; }
}
