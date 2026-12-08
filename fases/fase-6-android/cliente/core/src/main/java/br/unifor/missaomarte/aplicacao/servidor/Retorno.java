package br.unifor.missaomarte.aplicacao.servidor;

/** Callback de uma chamada ao servidor: recebe a resposta quando ela chega. */
@FunctionalInterface
public interface Retorno<T> {

    void receber(Resposta<T> resposta);
}
