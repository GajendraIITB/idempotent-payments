package dev.backend.payments;

import dev.backend.payments.gateway.FakeGatewayConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@Import({TestcontainersConfiguration.class, FakeGatewayConfig.class})
@SpringBootTest
@ActiveProfiles("test")
class IdempotentPaymentsApplicationTests {

    @Test
    void contextLoads() {
    }

}
