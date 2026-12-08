package br.unifor.missaomarte.aplicacao.servidor;

/**
 * Endereço, porta ou URL do servidor recusados na criação da
 * {@link ConfiguracaoDoServidor}. A mensagem já vem pronta para a tela.
 */
public class ConfiguracaoInvalidaException extends IllegalArgumentException {

    public ConfiguracaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
