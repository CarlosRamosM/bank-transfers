package dev.carlosramosm.mybank.authorization.config;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;


@Component
public class JwtTokenProvider {

    private final JwtEncoder jwtEncoder;
    private final Duration expiration;

    public JwtTokenProvider(final JwtEncoder jwtEncoder, final SecurityProperties securityProperties) {
        this.jwtEncoder = jwtEncoder;
        this.expiration = securityProperties.getExpiration();
    }

    public String issueToken(String subject) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("transfers-auth-service")
            .subject(subject)
            .issuedAt(now)
            .expiresAt(now.plus(expiration))
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
