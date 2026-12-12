package dev.backend.payments.idempotency;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "idempotency_keys")
public class IdempotencyKey {

    @Id
    private String key;

    private String requestHash;

    @Enumerated(EnumType.STRING)
    private IdempotencyStatus status;

    private Integer responseCode;

    @JdbcTypeCode(SqlTypes.JSON)
    private String responseBody;

    private Instant createdAt;
    private Instant expiresAt;

    protected IdempotencyKey() {}
}
