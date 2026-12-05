package dev.carlosramosm.mybank.transfer.annotation.validator;

import dev.carlosramosm.mybank.transfer.annotation.ValidCurrency;
import dev.carlosramosm.mybank.transfer.config.properties.TransfersProperties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;

public class ValidCurrencyValidator implements ConstraintValidator<ValidCurrency, String> {

    private final TransfersProperties properties;

    public ValidCurrencyValidator(final TransfersProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (StringUtils.isEmpty(value)) {
            return true;
        }
        return Arrays.stream(properties.getCurrencies()).anyMatch(value::equals);
    }
}
