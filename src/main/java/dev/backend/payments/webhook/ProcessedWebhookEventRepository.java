package dev.backend.payments.webhook;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedWebhookEventRepository extends JpaRepository<ProcessedWebhookEvent, String> {
    @Modifying
    @Query(value = """
            INSERT INTO processed_webhook_events (event_id, event_type)
            VALUES (:eventId, :eventType)
            ON CONFLICT (event_id) do nothing
    """, nativeQuery = true)
    int insertIfAbsent(@Param("eventId") String eventId, @Param("eventType") String eventType);
}
