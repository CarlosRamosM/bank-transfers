package dev.carlosramosm.mybank.transfer.annotation;

import dev.carlosramosm.mybank.transfer.annotation.validator.ValidCurrencyValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = ValidCurrencyValidator.class)
@Target({ElementType.METHOD, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidCurrency {

    String message() default "error.currency.invalid";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
