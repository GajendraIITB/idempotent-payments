package dev.backend.payments.webhook;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

public class WebhookSignatureVerifierTest {
    private static String sign(String body, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void acceptsGenuineSignature() throws Exception {
        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier("test_secret");
        String body = "{\"event\":\"order.paid\"}";
        String signature = sign(body, "test_secret");        // "Razorpay" signs it

        assertTrue(verifier.isValid(body, signature));        // your verifier must accept it
    }

    @Test
    void rejectsTamperedBody() throws Exception {
        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier("test_secret");
        String body = "{\"event\":\"order.paid\"}";
        String signature = sign(body, "test_secret");
        String tamperebody = "{\"event\":\"order.paid\",\"hacked\":true}" ;
        assertFalse(verifier.isValid(tamperebody, signature));
    }

    @Test
    void rejectWrongSecret() throws Exception {
        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier("test_secret");
        String body = "{\"event\":\"order.paid\"}";
        String signature = sign(body, "fake_test_secret");
        assertFalse(verifier.isValid(body, signature));
    }

    @Test
    void rejectMissingSignature() throws Exception {
        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier("test_secret");
        String body = "{\"event\":\"order.paid\"}";
        assertFalse(verifier.isValid(body, null));
    }
}
