package dev.backend.payments.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, String> {

    @Modifying
    @Query(value = """
        INSERT INTO idempotency_keys (key, request_hash, status, created_at, expires_at)
        VALUES (:key, :requestHash, 'IN_PROGRESS', now(), now() + INTERVAL '24 hours')
        ON CONFLICT (key) DO NOTHING
        """, nativeQuery = true)
    int insertIfAbsent(@Param("key") String key, @Param("requestHash") String requestHash);
}
