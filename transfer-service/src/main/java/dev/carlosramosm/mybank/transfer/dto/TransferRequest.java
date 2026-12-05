package dev.carlosramosm.mybank.transfer.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import dev.carlosramosm.mybank.transfer.annotation.ValidCurrency;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record TransferRequest(
    @NotNull(
        message = "error.amount.missing"
    )
    @Digits(
        integer = 18,
        fraction = 2,
        message = "error.amount.invalid.format"
    )
    @Positive(
        message = "error.amount.must.be.greater.than.zero"
    )
    BigDecimal amount,
    @ValidCurrency
    @NotBlank(
        message = "error.currency.missing"
    )
    String currency,
    @NotBlank(
        message = "error.origin.account.missing"
    )
    @JsonProperty("origin_account")
    @JsonAlias("original_account")
    String originAccount,
    @NotBlank(
        message = "error.destination.account.missing"
    )
    @JsonProperty("destination_account")
    String destinationAccount,
    @NotBlank(
        message = "error.description.missing"
    )
    String description
) {
}
