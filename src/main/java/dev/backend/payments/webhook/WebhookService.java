package dev.backend.payments.webhook;

import dev.backend.payments.payment.IllegalTransitionException;
import dev.backend.payments.payment.Payment;
import dev.backend.payments.payment.PaymentRepository;
import dev.backend.payments.payment.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

@Service
public class WebhookService {
    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final ProcessedWebhookEventRepository processedWebhookEventRepository;
    private final PaymentRepository paymentRepository;
    private final ObjectMapper objectMapper;
    public WebhookService(ProcessedWebhookEventRepository processedWebhookEventRepository, PaymentRepository paymentRepository, ObjectMapper objectMapper) {
        this.processedWebhookEventRepository = processedWebhookEventRepository;
        this.paymentRepository = paymentRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void handle(String eventId, String rawBody) {
        JsonNode root = objectMapper.readTree(rawBody);
        String eventType = root.path("event").asString();
        String orderId = root.path("payload").path("payment").path("entity").path("order_id").asString();

        int inserted = processedWebhookEventRepository.insertIfAbsent(eventId, eventType);
        if (inserted == 0) {
            return;   // a repeat: already processed, do nothing
        }

        if(!"order.paid".equals(eventType)) {
            log.info("Ignoring webhook event {} of type {}", eventId, eventType);
            return;
        }

        Optional<Payment> found = paymentRepository.findByGatewayOrderId(orderId);
        if (found.isEmpty()) {
            log.warn("No payment found for gateway order {} (event {})", orderId, eventId);
            return;
        }

        Payment payment = found.get();

        try {
            payment.transitionTo(PaymentStatus.SUCCEEDED);
        } catch (IllegalTransitionException e) {
            log.warn("Ignoring event {}: {}", eventId, e.getMessage());
        }
    }
}
