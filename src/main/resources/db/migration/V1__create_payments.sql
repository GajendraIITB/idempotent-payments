CREATE TABLE payments (
      id                        UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
      idempotency_key           VARCHAR(255) NOT NULL UNIQUE,
      stripe_payment_intent_id  VARCHAR(255) UNIQUE,
      amount                    BIGINT       NOT NULL CHECK (amount > 0),
      currency                  CHAR(3)      NOT NULL,
      status                    VARCHAR(32)  NOT NULL
          CHECK (status IN ('CREATED', 'PROCESSING', 'REQUIRES_ACTION',
                            'SUCCEEDED', 'FAILED', 'CANCELED')),
      customer_ref              VARCHAR(255) NOT NULL,
      version                   BIGINT       NOT NULL DEFAULT 0,
      created_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
      updated_at                TIMESTAMPTZ  NOT NULL DEFAULT now()
);