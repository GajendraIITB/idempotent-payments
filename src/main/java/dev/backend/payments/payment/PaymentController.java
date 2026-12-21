package dev.backend.payments.payment;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;


@RestController
public class PaymentController {
    private final PaymentService service;
    private final ObjectMapper objectMapper;

    public PaymentController(PaymentService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/payments")
    public ResponseEntity<String> createPayment(@RequestHeader("Idempotency-key") String key,
                                                @RequestBody String rawBody) {

        CreatePaymentRequest request = objectMapper.readValue(rawBody, CreatePaymentRequest.class);
        PaymentResult result = service.createPayment(key, rawBody, request);

        return ResponseEntity.status(result.statusCode()).contentType(MediaType.APPLICATION_JSON).body(result.body());
    }
}
