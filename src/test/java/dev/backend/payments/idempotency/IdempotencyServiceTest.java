package dev.backend.payments.idempotency;
import dev.backend.payments.gateway.FakeGatewayConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import dev.backend.payments.TestcontainersConfiguration;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import({TestcontainersConfiguration.class, FakeGatewayConfig.class})
@SpringBootTest
@ActiveProfiles("test")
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

    @Test
    void concurrentClaimsHaveExactlyOneWinner() throws InterruptedException {
        String key = UUID.randomUUID().toString();
        String body = "{\"amount\":50000,\"currency\":\"inr\",\"customerRef\":\"cust-1\"}";
        int threads = 100;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        List<ClaimOutcome> outcomeList = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                startGate.await();
                outcomeList.add(service.claim(key, body));
                return null;
            });
        }

        startGate.countDown();                                  // open the gate: all 100 fire
        pool.shutdown();                                        // no new tasks; let the running ones finish
        pool.awaitTermination(30, TimeUnit.SECONDS);    // block until all are done (max 30s)

        assertEquals(threads, outcomeList.size());
        long claimed = outcomeList.stream().filter(o -> o == ClaimOutcome.CLAIMED).count();
        assertEquals(1, claimed);
        long inProgress = outcomeList.stream().filter(o -> o == ClaimOutcome.IN_PROGRESS).count();
        assertEquals(threads - 1, inProgress);
    }
}
