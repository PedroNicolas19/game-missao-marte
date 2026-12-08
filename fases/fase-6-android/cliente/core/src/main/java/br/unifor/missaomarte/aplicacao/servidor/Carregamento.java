package br.unifor.missaomarte.aplicacao.servidor;

/**
 * Estado de uma chamada ao servidor vista pela tela (padrão State simples):
 * CARREGANDO até a resposta chegar, depois PRONTO (com o valor) ou ERRO (com a
 * mensagem). A tela desenha conforme o estado e nunca fica em branco.
 */
public final class Carregamento<T> {

    public enum Estado { CARREGANDO, PRONTO, ERRO }

    private Estado estado = Estado.CARREGANDO;
    private T valor;
    private String mensagem;
    private boolean naoAutorizado;

    /** Volta para CARREGANDO (nova tentativa). */
    public void iniciar() {
        estado = Estado.CARREGANDO;
        valor = null;
        mensagem = null;
        naoAutorizado = false;
    }

    public void receber(Resposta<T> resposta) {
        if (resposta.isSucesso()) {
            estado = Estado.PRONTO;
            valor = resposta.getValor();
        } else {
            estado = Estado.ERRO;
            mensagem = resposta.getMensagem();
            naoAutorizado = resposta.isNaoAutorizado();
        }
    }

    public Estado getEstado() { return estado; }
    public boolean isCarregando() { return estado == Estado.CARREGANDO; }
    public boolean isPronto() { return estado == Estado.PRONTO; }
    public boolean isErro() { return estado == Estado.ERRO; }
    /** O erro foi 401: a sessão não vale mais. */
    public boolean isNaoAutorizado() { return naoAutorizado; }
    public T getValor() { return valor; }
    public String getMensagem() { return mensagem; }
}
