package br.unifor.missaomarte.servidor.erro;

/** Um item da lista "erros" do ProblemDetail: qual campo e o que há de errado com ele. */
public record ErroDeCampo(String campo, String mensagem) {
}
