package br.unifor.missaomarte.servidor.seguranca;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

/** Implementa a {@link MaximoDeBytes}. Valor nulo é aceito: quem barra o nulo é o @NotNull. */
public class ValidadorMaximoDeBytes implements ConstraintValidator<MaximoDeBytes, String> {

    private int maximo;

    @Override
    public void initialize(MaximoDeBytes anotacao) {
        this.maximo = anotacao.value();
    }

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        return valor == null || valor.getBytes(StandardCharsets.UTF_8).length <= maximo;
    }
}
