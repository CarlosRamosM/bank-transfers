package dev.carlosramosm.mybank.authorization.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties(prefix = "security")
public class SecurityProperties {

    private String secret;

    private String secretKey;

    private Duration expiration = Duration.ofHours(1);
}
