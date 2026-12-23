package dev.backend.payments.webhook;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WebhookController {
    private final WebhookSignatureVerifier verifier;
    private final WebhookService webhookService;

    public WebhookController(WebhookSignatureVerifier verifier, WebhookService webhookService) {
        this.verifier = verifier;
        this.webhookService = webhookService;
    }

    // Both headers are required = false on purpose:
    // if a header is missing, Spring passes null instead of rejecting the request itself,
    // so OUR checks below decide the response, in OUR order:
    //   1. signature first  -> missing/invalid = 401 (nothing unverified ever reaches the DB)
    //   2. event id second  -> missing = 400 (we cannot dedupe without it)
    // With required = true, Spring would answer a generic 400 before the signature check runs.
    @PostMapping("/webhooks/razorpay")
    public ResponseEntity<Void> receive(
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId,
            @RequestBody String rawBody
    ) {

        if(!verifier.isValid(rawBody, signature)) {
            return ResponseEntity.status(401).build();      // forged or unsigned → reject
        }

        if (eventId == null || eventId.isBlank()) {
            return ResponseEntity.badRequest().build();     // can't dedupe without an ID
        }

        webhookService.handle(eventId, rawBody);
        return ResponseEntity.ok().build();
    }
}
