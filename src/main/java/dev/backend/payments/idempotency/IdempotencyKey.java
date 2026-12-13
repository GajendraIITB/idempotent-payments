package dev.backend.payments.idempotency;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "idempotency_keys")
public class IdempotencyKey {

    @Id
    private String key;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 64)
    private String requestHash;

    @Enumerated(EnumType.STRING)
    private IdempotencyStatus status;

    private Integer responseCode;

    @JdbcTypeCode(SqlTypes.JSON)
    private String responseBody;

    private Instant createdAt;
    private Instant expiresAt;

    protected IdempotencyKey() {}

    public IdempotencyKey(String key, String requestHash) {
        this.key = key;
        this.requestHash = requestHash;

        Instant now = Instant.now();
        this.status = IdempotencyStatus.IN_PROGRESS;
        this.createdAt = now;
        this.expiresAt = now.plus(Duration.ofHours(24));
    }

    public void complete(int responseCode, String responseBody) {
        if (this.status == IdempotencyStatus.COMPLETED) {
            throw new IllegalStateException("Idempotency key " + key + " is already completed");
        }

        this.status = IdempotencyStatus.COMPLETED;
        this.responseCode = responseCode;
        this.responseBody = responseBody;
    }

    public String getKey() { return key; }

    public String getRequestHash() { return requestHash; }

    public IdempotencyStatus getStatus() { return status; }

    public Integer getResponseCode() { return responseCode; }

    public String getResponseBody() { return responseBody; }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getExpiresAt() { return expiresAt; }
}
