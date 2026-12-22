CREATE TABLE processed_webhook_events (
    event_id     VARCHAR(255)    primary key,
    event_type   VARCHAR(100)    NOT NULL,
    received_at  TIMESTAMPTZ     NOT NULL DEFAULT now()
)