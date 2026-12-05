package dev.carlosramosm.mybank.transfer;

import dev.carlosramosm.mybank.transfer.support.IntegrationTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("TransferServiceApplicationTests")
class TransferServiceApplicationTests extends IntegrationTestBase {

    private static final String ACCOUNTS_URL = "/api/v1/accounts";
    private static final String TRANSFERS_URL = "/api/v1/transfers";
    private static final String ACCOUNT_BODY = """
        {"account": "12345678"}
        """;

    @Test
    @DisplayName("accounts without token return unauthorized")
    void accounts_withoutToken_returnUnauthorized() throws Exception {
        mockMvc.perform(post(ACCOUNTS_URL).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT_BODY))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")));
    }

    @Test
    @DisplayName("transfers without token return unauthorized")
    void transfers_withoutToken_returnUnauthorized() throws Exception {
        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("valid token is accepted")
    void validToken_isAccepted() throws Exception {
        performWithToken(token(secret, ISSUER, Instant.now(), Duration.ofHours(1)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("expired token returns unauthorized")
    void expiredToken_returnUnauthorized() throws Exception {
        var issuedAt = Instant.now().minus(Duration.ofHours(2));
        performWithToken(token(secret, ISSUER, issuedAt, Duration.ofHours(1)))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("expired")));
    }

    @Test
    @DisplayName("token expired within clock skew is accepted")
    void tokenExpiredWithinClockSkew_isAccepted() throws Exception {
        var issuedAt = Instant.now().minus(Duration.ofMinutes(1));
        performWithToken(token(secret, ISSUER, issuedAt, Duration.ofSeconds(58)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("token expired beyond clock skew returns unauthorized")
    void tokenExpiredBeyondClockSkew_returnUnauthorized() throws Exception {
        var issuedAt = Instant.now().minus(Duration.ofMinutes(1));
        performWithToken(token(secret, ISSUER, issuedAt, Duration.ofSeconds(50)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("token with wrong issuer returns unauthorized")
    void wrongIssuer_returnUnauthorized() throws Exception {
        performWithToken(token(secret, "another-issuer", Instant.now(), Duration.ofHours(1)))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("iss")));
    }

    @Test
    @DisplayName("token signed by another key returns unauthorized")
    void wrongSignature_returnUnauthorized() throws Exception {
        performWithToken(token("another-secret-key-that-is-at-least-32-bytes", ISSUER, Instant.now(), Duration.ofHours(1)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("malformed token returns unauthorized")
    void malformedToken_returnUnauthorized() throws Exception {
        performWithToken("abc.def.ghi")
            .andExpect(status().isUnauthorized());
    }

    private ResultActions performWithToken(final String token) throws Exception {
        return mockMvc.perform(post(ACCOUNTS_URL)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(ACCOUNT_BODY));
    }
}
