package ma.unicampus.core.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ForcageValideValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ForcageValide {

    String message() default "Une justification d’au moins 10 caractères est obligatoire pour forcer un prérequis (RM-02).";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
