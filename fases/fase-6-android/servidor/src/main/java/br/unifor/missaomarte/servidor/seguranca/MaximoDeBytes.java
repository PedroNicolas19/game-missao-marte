package br.unifor.missaomarte.servidor.seguranca;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Limita o tamanho de um texto em bytes (UTF-8), e não em caracteres. Existe por
 * causa do BCrypt: ele só lê os 72 primeiros bytes da senha e ignora o resto em
 * silêncio. Uma letra acentuada ocupa 2 bytes, então 72 bytes podem ser menos
 * de 72 caracteres.
 */
@Documented
@Constraint(validatedBy = ValidadorMaximoDeBytes.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaximoDeBytes {

    int value();

    String message() default "Texto longo demais.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
