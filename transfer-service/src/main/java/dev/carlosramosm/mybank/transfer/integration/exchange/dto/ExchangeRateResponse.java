package dev.carlosramosm.mybank.transfer.integration.exchange.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonIgnoreProperties(ignoreUnknown = true)
public record ExchangeRateResponse(
    String date,
    String base,
    String quote,
    BigDecimal rate
) {
}
