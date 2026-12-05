package dev.carlosramosm.mybank.transfer.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import dev.carlosramosm.mybank.transfer.dto.base.ResponseBase;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class AccountBalanceResponse extends ResponseBase {

    @JsonProperty(
        value = "account_balance",
        required = true,
        index = 2
    )
    private BigDecimal accountBalance;
}
