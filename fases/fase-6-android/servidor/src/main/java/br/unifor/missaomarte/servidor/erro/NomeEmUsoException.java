package br.unifor.missaomarte.servidor.erro;

/** Já existe um usuário com esse nome (sem diferenciar maiúsculas de minúsculas). Vira 409. */
public class NomeEmUsoException extends RuntimeException {

    public NomeEmUsoException() {
        super("Esse nome já está em uso.");
    }
}
