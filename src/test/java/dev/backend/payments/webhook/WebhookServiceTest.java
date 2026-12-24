package dev.backend.payments.webhook;

import dev.backend.payments.TestcontainersConfiguration;
import dev.backend.payments.gateway.FakeGatewayConfig;
import dev.backend.payments.payment.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, FakeGatewayConfig.class})
public class WebhookServiceTest {
    @Autowired
    WebhookService webhookService;

    @Autowired
    PaymentService paymentService;

    @Autowired
    PaymentRepository repository;

    @Test
    void orderPaidMarksPaymentSucceeded() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        CreatePaymentRequest request = new CreatePaymentRequest(50000, "inr", "cust-1");
        PaymentResult result = paymentService.createPayment(key, body, request);

        String orderId = "order_fake_" + key;
        String webhookJson = "{\"event\":\"order.paid\",\"payload\":{\"payment\":{\"entity\":{\"order_id\":\"" + orderId + "\"}}}}";

        webhookService.handle("evt_" + key, webhookJson);
        Payment payment = repository.findByGatewayOrderId(orderId).orElseThrow();
        assertEquals(PaymentStatus.SUCCEEDED, payment.getStatus());
    }

    @Test
    void repeatedEventIsIgnored() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        CreatePaymentRequest request = new CreatePaymentRequest(50000, "inr", "cust-1");
        PaymentResult result = paymentService.createPayment(key, body, request);

        String orderId = "order_fake_" + key;
        String webhookJson = "{\"event\":\"order.paid\",\"payload\":{\"payment\":{\"entity\":{\"order_id\":\"" + orderId + "\"}}}}";

        webhookService.handle("evt_" + key, webhookJson);
        webhookService.handle("evt_" + key, webhookJson);

        Payment payment = repository.findByGatewayOrderId(orderId).orElseThrow();
        assertEquals(PaymentStatus.SUCCEEDED, payment.getStatus());
    }
}
