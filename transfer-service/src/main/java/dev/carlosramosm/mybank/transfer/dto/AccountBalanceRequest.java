package dev.carlosramosm.mybank.transfer.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record AccountBalanceRequest(

    @NotBlank(
        message = "error.account.missing"
    )
    @JsonProperty("account")
    String accountNumber
) {
}
