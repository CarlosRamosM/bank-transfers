package dev.carlosramosm.mybank.transfer.unit.validator;

import dev.carlosramosm.mybank.transfer.annotation.validator.ValidCurrencyValidator;
import dev.carlosramosm.mybank.transfer.config.properties.TransfersProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ValidCurrencyValidatorTest")
class ValidCurrencyValidatorTest {

    @Test
    @DisplayName("isValid accepts the single configured currency")
    void isValid_singleCurrency_accepts() {
        assertThat(validator("USD").isValid("USD", null)).isTrue();
    }

    @Test
    @DisplayName("isValid accepts any of several configured currencies")
    void isValid_severalCurrencies_acceptsEach() {
        var validator = validator("USD", "EUR");
        assertThat(validator.isValid("USD", null)).isTrue();
        assertThat(validator.isValid("EUR", null)).isTrue();
    }

    @Test
    @DisplayName("isValid rejects a currency not configured")
    void isValid_unknownCurrency_returnFalse() {
        assertThat(validator("USD", "EUR").isValid("MXN", null)).isFalse();
    }

    @Test
    @DisplayName("isValid delegates empty values to @NotBlank")
    void isValid_emptyValue_accepts() {
        assertThat(validator("USD").isValid("", null)).isTrue();
        assertThat(validator("USD").isValid(null, null)).isTrue();
    }

    private static ValidCurrencyValidator validator(final String... currencies) {
        var properties = new TransfersProperties();
        properties.setCurrencies(currencies);
        return new ValidCurrencyValidator(properties);
    }
}
