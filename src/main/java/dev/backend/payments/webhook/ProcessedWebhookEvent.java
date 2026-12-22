package dev.backend.payments.webhook;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

@Entity
@Table(name = "processed_webhook_events")
public class ProcessedWebhookEvent {
    @Id
    private String eventId;
    private String eventType;
    private Instant receivedAt;

    protected ProcessedWebhookEvent() {}
}
