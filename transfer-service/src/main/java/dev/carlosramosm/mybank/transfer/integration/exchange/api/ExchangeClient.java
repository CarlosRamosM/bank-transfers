package dev.carlosramosm.mybank.transfer.integration.exchange.api;

import dev.carlosramosm.mybank.transfer.integration.exchange.dto.ExchangeRateResponse;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

@HttpExchange("/v2")
public interface ExchangeClient {

    @GetExchange(value = "/rates", accept = "application/json")
    List<ExchangeRateResponse> getExchangeRate(@RequestParam("base") String base, @RequestParam("quotes") String quotes);
}
