package dev.carlosramosm.mybank.transfer.support;

import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class ExchangeApiMock {

    public static final String GROUP = "exchange";

    public static final String USD_TO_CAD_URL = "http://exchange-api.test/v2/rates?base=USD&quotes=CAD";

    private MockRestServiceServer server;

    void bindTo(final RestClient.Builder builder) {
        server = MockRestServiceServer.bindTo(builder).build();
    }

    public void reset() {
        server.reset();
    }

    public void verify() {
        server.verify();
    }

    public void respondUsdToCadRate(final String rate) {
        respondUsdToCadRate(rate, ExpectedCount.once());
    }

    public void respondUsdToCadRate(final String rate, final ExpectedCount count) {
        var body = """
            [{"date":"2026-12-04","base":"USD","quote":"CAD","rate":%s}]
            """.formatted(rate);
        server.expect(count, requestTo(USD_TO_CAD_URL))
            .andExpect(method(GET))
            .andRespond(withSuccess(body, APPLICATION_JSON));
    }

    public void respondServerError() {
        server.expect(requestTo(USD_TO_CAD_URL))
            .andExpect(method(GET))
            .andRespond(withServerError());
    }

    public void respondTimeout() {
        server.expect(requestTo(USD_TO_CAD_URL))
            .andExpect(method(GET))
            .andRespond(withException(new SocketTimeoutException("Read timed out")));
    }
}
