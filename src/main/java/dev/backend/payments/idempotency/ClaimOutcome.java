package dev.backend.payments.idempotency;

public enum ClaimOutcome {
    CLAIMED, REPLAY, IN_PROGRESS, HASH_MISMATCH
}

