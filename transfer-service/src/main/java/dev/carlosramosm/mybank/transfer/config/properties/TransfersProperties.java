package dev.carlosramosm.mybank.transfer.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Setter
@Getter
@Configuration
@ConfigurationProperties(prefix = "transfer")
public class TransfersProperties {

    private String[] currencies;
}
