package dev.carlosramosm.mybank.transfer.integration.exchange.config;

import dev.carlosramosm.mybank.transfer.integration.exchange.api.ExchangeClient;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(group = "exchange", types = ExchangeClient.class)
public class ExchangeClientConfig {
}
