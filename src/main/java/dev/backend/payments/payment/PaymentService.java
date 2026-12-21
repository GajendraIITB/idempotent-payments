package dev.backend.payments.payment;

import dev.backend.payments.gateway.GatewayResult;
import dev.backend.payments.gateway.PaymentGateway;
import dev.backend.payments.idempotency.ClaimOutcome;
import dev.backend.payments.idempotency.IdempotencyKey;
import dev.backend.payments.idempotency.IdempotencyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentGateway gateway;
    private final PaymentRepository repository;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public PaymentService(PaymentGateway gateway, PaymentRepository repository, IdempotencyService idempotencyService, ObjectMapper objectMapper) {
        this.gateway = gateway;
        this.repository = repository;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    public PaymentResult createPayment(String idempotencyKey, String rawBody, CreatePaymentRequest request) {
        ClaimOutcome outcome = idempotencyService.claim(idempotencyKey, rawBody);
        return switch (outcome) {
            case HASH_MISMATCH -> new PaymentResult(422, "{\"error\":\"Idempotency key reused with a different request\"}");
            case IN_PROGRESS -> new PaymentResult(409, "{\"error\":\"Request with this key is still in progress\"}");
            case REPLAY -> {
                IdempotencyKey saved = idempotencyService.getKey(idempotencyKey);
                yield new PaymentResult(saved.getResponseCode(), saved.getResponseBody());
            }

            case CLAIMED -> {
                // create
                Payment payment = new Payment(idempotencyKey, request.amount(), request.currency(), request.customerRef());
                // save
                payment = repository.save(payment);
                // charge
                GatewayResult result;
                try {
                    result = gateway.createPayment(idempotencyKey, request.amount(), request.currency());
                } catch(RuntimeException ex) {
                    log.error("Gateway call failed for idempotency key {}", idempotencyKey, ex);
                    payment.transitionTo(PaymentStatus.FAILED);
                    repository.save(payment);

                    String errorJson = "{\"error\":\"Payment gateway error\",\"paymentId\":\"" + payment.getId() + "\"}";
                    idempotencyService.complete(idempotencyKey, 502, errorJson);
                    yield new PaymentResult(502, errorJson);
                }
                payment.attachGatewayOrderId(result.orderId());
                payment.transitionTo(PaymentStatus.PROCESSING);
                if (result.status() != PaymentStatus.PROCESSING) {
                    payment.transitionTo(result.status());
                }
                payment = repository.save(payment);

                PaymentResponse paymentResponse = new PaymentResponse(
                        payment.getId(),
                        payment.getStatus().name(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getGatewayOrderId()
                );

                String json = objectMapper.writeValueAsString(paymentResponse); // obj -> jsontext
                idempotencyService.complete(idempotencyKey, 201, json); // save it for replays
                yield new PaymentResult(201, json);
            }
        };
    }
}
