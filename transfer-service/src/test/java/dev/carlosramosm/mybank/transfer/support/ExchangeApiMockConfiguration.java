package dev.carlosramosm.mybank.transfer.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;

@TestConfiguration(proxyBeanMethods = false)
public class ExchangeApiMockConfiguration {

    @Bean
    public ExchangeApiMock exchangeApiMock() {
        return new ExchangeApiMock();
    }

    @Bean
    public RestClientHttpServiceGroupConfigurer exchangeApiMockConfigurer(final ExchangeApiMock exchangeApiMock) {
        return new RestClientHttpServiceGroupConfigurer() {
            @Override
            public void configureGroups(final Groups<RestClient.Builder> groups) {
                groups.filterByName(ExchangeApiMock.GROUP)
                    .forEachClient((group, builder) -> exchangeApiMock.bindTo(builder));
            }

            @Override
            public int getOrder() {
                return Ordered.LOWEST_PRECEDENCE;
            }
        };
    }
}
