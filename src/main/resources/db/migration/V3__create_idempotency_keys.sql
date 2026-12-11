CREATE TABLE idempotency_keys (
    key              VARCHAR(255)       PRIMARY KEY,
    request_hash     CHAR(64)           NOT NULL,
    status           VARCHAR(16)        NOT NULL        CHECK(status in ('IN_PROGRESS', 'COMPLETED')),
    response_code    INT,
    response_body    JSONB,
    created_at       TIMESTAMPTZ        NOT NULL        DEFAULT now(),
    expires_at       TIMESTAMPTZ        NOT NULL        DEFAULT now() + INTERVAL '24 hours'
);