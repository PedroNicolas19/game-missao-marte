package br.unifor.missaomarte.servidor.erro;

/** Usuário inexistente ou senha errada: de propósito, a mesma exceção para os dois. Vira 401. */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("Usuário ou senha inválidos.");
    }
}
