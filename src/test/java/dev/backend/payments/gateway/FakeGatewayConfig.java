package dev.backend.payments.gateway;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class FakeGatewayConfig {
    @Bean
    FakePaymentGateway fakePaymentGateway() {
        return new FakePaymentGateway();
    }
}
