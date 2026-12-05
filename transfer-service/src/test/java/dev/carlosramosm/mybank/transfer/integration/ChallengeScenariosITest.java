package dev.carlosramosm.mybank.transfer.integration;

import dev.carlosramosm.mybank.transfer.dm.repository.AccountRepository;
import dev.carlosramosm.mybank.transfer.support.IntegrationTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("ChallengeScenariosITest")
@Sql(scripts = {"/sql/clean-data.sql", "classpath:db/migration/V1.1__Init_Account_Data.sql"})
public class ChallengeScenariosITest extends IntegrationTestBase {

    @Autowired
    private AccountRepository accountRepository;

    @Test
    @DisplayName("account service example returns preloaded balance")
    void accountExample_returnPreloadedBalance() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                .header(HttpHeaders.AUTHORIZATION, bearerToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"account": "12345600"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"))
            .andExpect(jsonPath("$.errors").isEmpty())
            .andExpect(jsonPath("$.account_balance").value(70000.0));
    }

    @Test
    @DisplayName("transfer example 1: 5000 USD from 12345600 succeeds")
    void transferExample_success() throws Exception {
        exchangeApi.respondUsdToCadRate("1.43");
        transfer("""
            {
              "amount": 5000,
              "currency": "USD",
              "origin_account": "12345600",
              "destination_account": "12345601",
              "description": "Loan Pay"
            }
            """)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"))
            .andExpect(jsonPath("$.errors").isEmpty())
            .andExpect(jsonPath("$.tax_collected").value(closeTo(25.0, 0.0001)));
        exchangeApi.verify();
        assertBalance("12345600", "64975.00");
        assertBalance("12345601", "5500.00");
    }

    @Test
    @DisplayName("transfer example 2: 1000 USD from 12345601 returns insufficient-funds")
    void transferExample_insufficientFunds() throws Exception {
        transfer("""
            {
              "amount": 1000,
              "currency": "USD",
              "origin_account": "12345601",
              "destination_account": "12345600",
              "description": "hi"
            }
            """)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("insufficient-funds"))
            .andExpect(jsonPath("$.tax_collected").value(0.0));
        exchangeApi.verify();
        assertBalance("12345601", "500.00");
    }

    @Test
    @DisplayName("transfer example 3: 10 USD from 12345603 returns limit_exceeded")
    void transferExample_limitExceeded() throws Exception {
        transfer("""
            {
              "amount": 10,
              "currency": "USD",
              "origin_account": "12345603",
              "destination_account": "12345604",
              "description": "hi"
            }
            """)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("limit_exceeded"))
            .andExpect(jsonPath("$.tax_collected").value(0.0));
        exchangeApi.verify();
        assertBalance("12345603", "969.94");
    }

    private ResultActions transfer(final String body) throws Exception {
        return mockMvc.perform(post("/api/v1/transfers")
            .header(HttpHeaders.AUTHORIZATION, bearerToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }

    private void assertBalance(final String accountNumber, final String expected) {
        var account = accountRepository.findByNumber(accountNumber).orElseThrow();
        assertThat(account.getAmount()).isEqualByComparingTo(new BigDecimal(expected));
    }
}
