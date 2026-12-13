package dev.backend.payments.idempotency;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdempotencyService {

    private final IdempotencyKeyRepository repository;
    public IdempotencyService(IdempotencyKeyRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ClaimOutcome claim(String key, String requestBody) {
        String requestHash = RequestHasher.sha256(requestBody);
        int inserted = repository.insertIfAbsent(key, requestHash);
        if (inserted == 1) return ClaimOutcome.CLAIMED;
        IdempotencyKey existingKey = repository.findById(key).orElseThrow();
        if (!existingKey.getRequestHash().equals(requestHash)) {
            return ClaimOutcome.HASH_MISMATCH;
        }
        if (existingKey.getStatus() == IdempotencyStatus.IN_PROGRESS) {
            return ClaimOutcome.IN_PROGRESS;
        }

        return ClaimOutcome.REPLAY;
    }

    @Transactional
    public void complete(String key, int responseCode, String responseBody) {
        IdempotencyKey existingKey = repository.findById(key).orElseThrow();
        existingKey.complete(responseCode, responseBody);
    }

    @Transactional(readOnly = true)
    public IdempotencyKey getKey(String key) {
        return repository.findById(key).orElseThrow();
    }
}
