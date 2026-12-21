package dev.backend.payments.payment;

import dev.backend.payments.TestcontainersConfiguration;
import dev.backend.payments.gateway.FakeGatewayConfig;
import dev.backend.payments.gateway.FakePaymentGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, FakeGatewayConfig.class})
public class PaymentServiceTest {
    @Autowired
    PaymentService paymentService;

    @Autowired
    FakePaymentGateway fakePaymentGateway;

    @Test
    void duplicateRequestChargesOnlyOnce() {
        String key = UUID.randomUUID().toString();
        String rawBody = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";
        CreatePaymentRequest request = new CreatePaymentRequest(50000, "inr", "cust-1");

        int before = fakePaymentGateway.getCallCount();

        // calling twice
        PaymentResult first = paymentService.createPayment(key, rawBody, request);
        PaymentResult second = paymentService.createPayment(key, rawBody, request);
        assertEquals(201, first.statusCode());
        assertEquals(201, second.statusCode());

        assertEquals(first.body(), second.body());
        assertEquals(1, fakePaymentGateway.getCallCount() - before);
    }

    @Test
    void gatewayFailureCompletesKeyWith502AndRetryReplays() {
        String key = UUID.randomUUID().toString();
        String rawBody = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        CreatePaymentRequest request = new CreatePaymentRequest(50000, "inr", "cust-1");
        int before = fakePaymentGateway.getCallCount();
        fakePaymentGateway.setShouldFail(true);

        try {
            PaymentResult createPayment = paymentService.createPayment(key, rawBody, request);
            PaymentResult secondCreatePayment = paymentService.createPayment(key, rawBody, request);

            assertEquals(502, createPayment.statusCode());
            assertEquals(502, secondCreatePayment.statusCode());
            assertEquals(createPayment.body(), secondCreatePayment.body());
            assertEquals(1, fakePaymentGateway.getCallCount() - before);
        } finally {
            fakePaymentGateway.setShouldFail(false);
        }
    }
}
