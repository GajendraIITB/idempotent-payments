package dev.backend.payments.webhook;

import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class WebhookSignatureVerifier {
    private final String webhookSecret;

    public WebhookSignatureVerifier(@Value("${razorpay.webhook-secret}") String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }

    public boolean isValid(String rawBody, String signature) {
        if(signature == null || signature.isBlank()) {
            return false;
        }

        try {
            return Utils.verifyWebhookSignature(rawBody, signature, webhookSecret);
        } catch(RazorpayException e) {
            return false;
        }
    }
}
