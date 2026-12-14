package dev.backend.payments.idempotency;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import dev.backend.payments.TestcontainersConfiguration;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class IdempotencyServiceTest {
    @Autowired
    IdempotencyService service;

    @Test
    void newKeyIsClaimed() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";
        assertEquals(ClaimOutcome.CLAIMED, service.claim(key, body));
    }

    @Test
    void sameRequestWhileInProgressReturnsInProgress() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        service.claim(key, body);
        ClaimOutcome secondClaim = service.claim(key, body);
        assertEquals(ClaimOutcome.IN_PROGRESS, secondClaim);
    }

    @Test
    void sameRequestAfterCompletionReturnsReplay() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        service.claim(key, body);
        service.complete(key, 201, "{\"id\":\"p1\",\"status\":\"PROCESSING\"}");
        ClaimOutcome second = service.claim(key, body);

        assertEquals(ClaimOutcome.REPLAY, second);
    }

    @Test
    void differentBodyReturnsHashMismatch() {
        String key = UUID.randomUUID().toString();
        String body1 = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";
        String body2 = "{\"amount\":99999,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        service.claim(key, body1);
        ClaimOutcome second = service.claim(key, body2);

        assertEquals(ClaimOutcome.HASH_MISMATCH, second);
    }

    @Test
    void differentBodyAfterCompletionStillReturnsHashMismatch() {
        String key = UUID.randomUUID().toString();
        String body1 = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";
        String body2 = "{\"amount\":99999,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        service.claim(key, body1);
        service.complete(key, 201, "{\"id\":\"p1\",\"status\":\"PROCESSING\"}");
        ClaimOutcome second = service.claim(key, body2);

        assertEquals(ClaimOutcome.HASH_MISMATCH, second);
    }

    @Test
    void completeSavesResponseAndMarksCompleted() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        service.claim(key, body);
        service.complete(key, 201, "{\"id\":\"p1\",\"status\":\"PROCESSING\"}");
        IdempotencyKey saved = service.getKey(key);

        assertEquals(IdempotencyStatus.COMPLETED, saved.getStatus());
        assertEquals(201, saved.getResponseCode());
    }

    @Test
    void completingTwiceThrows() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";
        String responseJson = "{\"id\":\"p1\",\"status\":\"PROCESSING\"}";

        service.claim(key, body);
        service.complete(key, 201, responseJson);

        assertThrows(IllegalStateException.class, () -> service.complete(key, 201, responseJson));
    }

    @Test
    void getKeyReturnsSavedResponse() {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";

        service.claim(key, body);
        service.complete(key, 201, "{\"id\":\"p1\",\"status\":\"PROCESSING\"}");
        String savedBody = service.getKey(key).getResponseBody();

        // JSONB normalizes whitespace/key order, so check content rather than exact text
        assertTrue(savedBody.contains("\"id\"") && savedBody.contains("\"p1\""));
        assertTrue(savedBody.contains("\"status\"") && savedBody.contains("\"PROCESSING\""));
    }
}
