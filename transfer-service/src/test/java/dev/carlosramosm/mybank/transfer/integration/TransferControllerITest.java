package dev.carlosramosm.mybank.transfer.integration;

import dev.carlosramosm.mybank.transfer.dm.repository.AccountRepository;
import dev.carlosramosm.mybank.transfer.dm.repository.TransactionRepository;
import dev.carlosramosm.mybank.transfer.support.IntegrationTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("TransferControllerITest")
public class TransferControllerITest extends IntegrationTestBase {

    private static final String TRANSFERS_URL = "/api/v1/transfers";
    private static final String ORIGIN = "12345678";
    private static final String DESTINATION = "87654321";
    private static final String LOW_FUNDS = "11112222";

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    @DisplayName("transfer > 100 applies 0.5% tax, updates balances and returns CAD rate")
    void transfer_amountAbove100_returnOk() throws Exception {
        exchangeApi.respondUsdToCadRate("1.43");
        transfer(body(200, "USD", ORIGIN, DESTINATION))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"))
            .andExpect(jsonPath("$.tax_collected").value(closeTo(1.0, 0.0001)))
            .andExpect(jsonPath("$.CAD").value(closeTo(1.43, 0.0001)))
            .andExpect(jsonPath("$.errors").isArray())
            .andExpect(jsonPath("$.errors").isEmpty());
        exchangeApi.verify();
        assertBalance(ORIGIN, "799.00");
        assertBalance(DESTINATION, "700.00");
        var transactions = transactionRepository.findAll();
        assertThat(transactions).hasSize(1);
        var saved = transactions.get(0);
        assertThat(saved.getAmount()).isEqualByComparingTo("200.00");
        assertThat(saved.getTaxCollected()).isEqualByComparingTo("1.00");
        assertThat(saved.getPurpose()).isEqualTo("Integration test");
    }

    @Test
    @DisplayName("transfer exactly 100 applies 0.2% tax")
    void transfer_amountExactly100_returnOk() throws Exception {
        exchangeApi.respondUsdToCadRate("1.43");
        transfer(body(100, "USD", ORIGIN, DESTINATION))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tax_collected").value(closeTo(0.2, 0.0001)));
        exchangeApi.verify();
        assertBalance(ORIGIN, "899.80");
        assertBalance(DESTINATION, "600.00");
    }

    @Test
    @DisplayName("transfer < 100 applies 0.2% tax")
    void transfer_amountBelow100_returnOk() throws Exception {
        exchangeApi.respondUsdToCadRate("1.43");
        transfer(body(50, "USD", ORIGIN, DESTINATION))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tax_collected").value(closeTo(0.1, 0.0001)));
        exchangeApi.verify();
        assertBalance(ORIGIN, "949.90");
        assertBalance(DESTINATION, "550.00");
    }

    @Test
    @DisplayName("transfer with insufficient funds return bad request")
    void transfer_insufficientFunds_returnBadRequest() throws Exception {
        transfer(body(200, "USD", LOW_FUNDS, DESTINATION))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("insufficient-funds"))
            .andExpect(jsonPath("$.tax_collected").value(0.0));
        exchangeApi.verify();
        assertBalance(LOW_FUNDS, "50.00");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("transfer of whole balance without room for tax return bad request")
    void transfer_balanceDoesNotCoverTax_returnBadRequest() throws Exception {
        transfer(body(50, "USD", LOW_FUNDS, DESTINATION))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0]").value("insufficient-funds"));
        exchangeApi.verify();
        assertBalance(LOW_FUNDS, "50.00");
        assertBalance(DESTINATION, "500.00");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("transfer accepts original_account as alias of origin_account")
    void transfer_originalAccountAlias_returnOk() throws Exception {
        exchangeApi.respondUsdToCadRate("1.43");
        transfer("""
            {
              "amount": 200,
              "currency": "USD",
              "original_account": "%s",
              "destination_account": "%s",
              "description": "Alias test"
            }
            """.formatted(ORIGIN, DESTINATION))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"));
        exchangeApi.verify();
        assertBalance(ORIGIN, "799.00");
    }

    @Test
    @DisplayName("transfer from unknown origin account return bad request")
    void transfer_unknownOrigin_returnBadRequest() throws Exception {
        transfer(body(200, "USD", "00000000", DESTINATION))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0]").value("account not found"));
        exchangeApi.verify();
    }

    @Test
    @DisplayName("transfer to unknown destination account return bad request")
    void transfer_unknownDestination_returnBadRequest() throws Exception {
        transfer(body(200, "USD", ORIGIN, "00000000"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0]").value("account not found"));
        exchangeApi.verify();
        assertBalance(ORIGIN, "1000.00");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("fourth transfer of the day return bad request")
    void transfer_dailyLimitExceeded_returnBadRequest() throws Exception {
        exchangeApi.respondUsdToCadRate("1.43", ExpectedCount.times(3));
        for (int i = 0; i < 3; i++) {
            transfer(body(10, "USD", ORIGIN, DESTINATION))
                .andExpect(status().isOk());
        }
        transfer(body(10, "USD", ORIGIN, DESTINATION))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("limit_exceeded"))
            .andExpect(jsonPath("$.tax_collected").value(0.0));
        exchangeApi.verify();
        assertThat(transactionRepository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("transfer with unsupported currency return bad request")
    void transfer_unsupportedCurrency_returnBadRequest() throws Exception {
        transfer(body(200, "EUR", ORIGIN, DESTINATION))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("error.currency.invalid"));
        exchangeApi.verify();
        assertBalance(ORIGIN, "1000.00");
    }

    @Test
    @DisplayName("transfer with non positive amount return bad request")
    void transfer_nonPositiveAmount_returnBadRequest() throws Exception {
        transfer(body(0, "USD", ORIGIN, DESTINATION))
            .andExpect(status().isBadRequest());
        exchangeApi.verify();
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("transfer with missing required fields return bad request with every validation error")
    void transfer_missingFields_returnBadRequest() throws Exception {
        transfer("""
            {"amount": 100, "currency": "USD"}
            """)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors", containsInAnyOrder(
                "error.description.missing",
                "error.destination.account.missing",
                "error.origin.account.missing")))
            .andExpect(jsonPath("$.tax_collected").value(0.0))
            .andExpect(jsonPath("$.CAD").doesNotExist());
        exchangeApi.verify();
    }

    @Test
    @DisplayName("transfer with more than two decimals return bad request")
    void transfer_tooManyDecimals_returnBadRequest() throws Exception {
        transfer(body("10.005", "USD", ORIGIN, DESTINATION))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0]").value("error.amount.invalid.format"));
        exchangeApi.verify();
        assertBalance(ORIGIN, "1000.00");
    }

    @Test
    @DisplayName("transfer with decimal amount keeps exact precision")
    void transfer_decimalAmount_keepsPrecision() throws Exception {
        exchangeApi.respondUsdToCadRate("1.43");
        transfer(body("0.10", "USD", ORIGIN, DESTINATION))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tax_collected").value(0.0));
        exchangeApi.verify();
        assertBalance(ORIGIN, "999.90");
        assertBalance(DESTINATION, "500.10");
    }

    @Test
    @DisplayName("transfer with malformed JSON body return bad request")
    void transfer_malformedBody_returnBadRequest() throws Exception {
        transfer("{\"amount\": \"abc\"")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("malformed request body"));
        exchangeApi.verify();
    }

    @Test
    @DisplayName("transfer to the same account return bad request")
    void transfer_sameAccount_returnBadRequest() throws Exception {
        transfer(body(10, "USD", ORIGIN, ORIGIN))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0]").value("origin and destination accounts must be different"));
        exchangeApi.verify();
        assertBalance(ORIGIN, "1000.00");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("concurrent transfers cannot overdraw the origin account")
    void transfer_concurrentRequests_doNotOverdraw() throws Exception {
        // 50.00 covers one transfer of 30 (+0.06 tax) but not two.
        exchangeApi.respondUsdToCadRate("1.43", ExpectedCount.once());
        var requests = 2;
        var ready = new CountDownLatch(requests);
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(requests);
        try {
            var results = new ArrayList<Future<Integer>>();
            for (int i = 0; i < requests; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return transfer(body(30, "USD", LOW_FUNDS, DESTINATION))
                        .andReturn().getResponse().getStatus();
                }));
            }
            ready.await();
            start.countDown();
            var statuses = new ArrayList<Integer>();
            for (var result : results) {
                statuses.add(result.get(30, TimeUnit.SECONDS));
            }
            assertThat(statuses).containsExactlyInAnyOrder(200, 400);
        } finally {
            executor.shutdownNow();
        }
        exchangeApi.verify();
        assertBalance(LOW_FUNDS, "19.94");
        assertBalance(DESTINATION, "530.00");
        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("exchange API server error return bad gateway and rolls back the transfer")
    void transfer_exchangeApiServerError_returnBadGateway() throws Exception {
        exchangeApi.respondServerError();
        transfer(body(200, "USD", ORIGIN, DESTINATION))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("exchange rate service unavailable"));
        exchangeApi.verify();
        assertBalance(ORIGIN, "1000.00");
        assertBalance(DESTINATION, "500.00");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("exchange API timeout return bad gateway and rolls back the transfer")
    void transfer_exchangeApiTimeout_returnBadGateway() throws Exception {
        exchangeApi.respondTimeout();
        transfer(body(200, "USD", ORIGIN, DESTINATION))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("exchange rate service unavailable"));
        exchangeApi.verify();
        assertBalance(ORIGIN, "1000.00");
        assertBalance(DESTINATION, "500.00");
        assertThat(transactionRepository.count()).isZero();
    }

    private ResultActions transfer(final String body) throws Exception {
        return mockMvc.perform(post(TRANSFERS_URL)
            .header(HttpHeaders.AUTHORIZATION, bearerToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }

    private static String body(final int amount, final String currency, final String origin, final String destination) {
        return body(String.valueOf(amount), currency, origin, destination);
    }

    private static String body(final String amount, final String currency, final String origin, final String destination) {
        return """
            {
              "amount": %s,
              "currency": "%s",
              "origin_account": "%s",
              "destination_account": "%s",
              "description": "Integration test"
            }
            """.formatted(amount, currency, origin, destination);
    }

    private void assertBalance(final String accountNumber, final String expected) {
        var account = accountRepository.findByNumber(accountNumber).orElseThrow();
        assertThat(account.getAmount()).isEqualByComparingTo(new BigDecimal(expected));
    }
}
