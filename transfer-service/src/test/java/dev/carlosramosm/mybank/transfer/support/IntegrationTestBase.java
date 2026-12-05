package dev.carlosramosm.mybank.transfer.support;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ExchangeApiMockConfiguration.class)
@Sql(scripts = {"/sql/clean-data.sql", "/sql/reset-test-data.sql"})
public abstract class IntegrationTestBase {

    protected static final String ISSUER = "transfers-auth-service";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ExchangeApiMock exchangeApi;

    @Value("${security.secret}")
    protected String secret;

    @BeforeEach
    void resetExchangeApi() {
        exchangeApi.reset();
    }

    protected String bearerToken() {
        return "Bearer " + token(secret, ISSUER, Instant.now(), Duration.ofHours(1));
    }

    protected static String token(final String signingSecret, final String issuer, final Instant issuedAt, final Duration ttl) {
        var key = new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        var claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject("admin")
            .issuedAt(issuedAt)
            .expiresAt(issuedAt.plus(ttl))
            .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
