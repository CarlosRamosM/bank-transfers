package dev.carlosramosm.mybank.transfer.integration;

import dev.carlosramosm.mybank.transfer.support.IntegrationTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("AccountControllerITest")
public class AccountControllerITest extends IntegrationTestBase {

    private static final String ACCOUNTS_URL = "/api/v1/accounts";

    @Test
    @DisplayName("fetch balance of existing account return ok")
    void fetchBalance_existingAccount_returnOk() throws Exception {
        fetchBalance("""
            {"account": "12345678"}
            """)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"))
            .andExpect(jsonPath("$.errors").isArray())
            .andExpect(jsonPath("$.errors").isEmpty())
            .andExpect(jsonPath("$.account_balance").value(1000.0));
    }

    @Test
    @DisplayName("fetch balance of unknown account return bad request")
    void fetchBalance_unknownAccount_returnBadRequest() throws Exception {
        fetchBalance("""
            {"account": "00000000"}
            """)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("account not found"));
    }

    @Test
    @DisplayName("fetch balance with blank account number return bad request")
    void fetchBalance_blankAccountNumber_returnBadRequest() throws Exception {
        fetchBalance("""
            {"account": ""}
            """)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("error.account.missing"));
    }

    @Test
    @DisplayName("fetch balance with non JSON body return unsupported media type")
    void fetchBalance_nonJsonBody_returnUnsupportedMediaType() throws Exception {
        mockMvc.perform(post(ACCOUNTS_URL)
                .header(HttpHeaders.AUTHORIZATION, bearerToken())
                .contentType(MediaType.TEXT_PLAIN)
                .content("12345678"))
            .andExpect(status().isUnsupportedMediaType());
    }

    private ResultActions fetchBalance(final String body) throws Exception {
        return mockMvc.perform(post(ACCOUNTS_URL)
            .header(HttpHeaders.AUTHORIZATION, bearerToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }
}
