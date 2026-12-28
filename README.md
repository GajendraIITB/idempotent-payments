# Idempotent Payments

A payment API that makes sure **retries never charge a customer twice**. It's built with Spring Boot and PostgreSQL, and it runs against **Razorpay test mode**.

Clients retry: networks time out, users double-click, mobile apps resend. In payments, a retry that creates a second charge is a real-money bug. This service makes every create-payment request **idempotent**: the same `Idempotency-Key` always produces exactly one order and the same response, even under 100 concurrent requests. Payment completion is driven by **verified, deduplicated webhooks**.

---

## Architecture

```mermaid
sequenceDiagram
    participant C as Client
    participant API as Payments API
    participant DB as PostgreSQL
    participant RP as Razorpay

    C->>API: POST /payments (Idempotency-Key)
    API->>DB: INSERT key ... ON CONFLICT DO NOTHING
    alt key claimed (first request)
        API->>DB: save payment (CREATED)
        API->>RP: create order (receipt = key)
        API->>DB: payment → PROCESSING, store response
        API-->>C: 201 + order id
    else key already completed
        API-->>C: replay the stored response, byte-for-byte
    end

    Note over C,RP: customer pays on Razorpay Checkout

    RP->>API: POST /webhooks/razorpay (order.paid, signed)
    API->>API: verify HMAC-SHA256 signature
    API->>DB: record event id (dedupe)
    API->>DB: payment → SUCCEEDED
    API-->>RP: 200
```

Code is organized **by feature**: `payment/`, `idempotency/`, `gateway/`, `webhook/`. Each feature splits into controller (HTTP), service (rules) and repository/gateway (I/O).

---

## Key design decisions

### 1. An atomic idempotency claim in the database
The first request for a key "claims" it with a single statement:
```sql
INSERT INTO idempotency_keys (key, request_hash) VALUES (?, ?) ON CONFLICT DO NOTHING
```
One row inserted means this request owns the key, and zero rows means someone else got there first. The decision is made by a **unique constraint in PostgreSQL**, not by application code, so it holds under any level of concurrency. A check-then-insert pattern would have a race window.

| Situation | Response |
|---|---|
| New key | process it → `201` |
| Same key, still being processed | `409 Conflict` |
| Same key, already completed | **replay** the stored status and body |
| Same key, **different** request body (SHA-256 hash mismatch) | `422` (key misuse) |
| Gateway failure | payment `FAILED`, key completed with `502`, so retries replay the 502 instead of hanging |

Stored responses are kept as `TEXT`, not `JSONB`, so replays are **byte-identical** (JSONB normalizes whitespace and key order).

### 2. A finite-state machine with immutable terminal states
```
CREATED ──► PROCESSING ──► SUCCEEDED
   │            │    ▲
   │            ▼    │
   │      REQUIRES_ACTION
   ▼            │
CANCELED / FAILED ◄┘
```
Allowed transitions live in one `EnumMap` table, and anything else throws `IllegalTransitionException`. A state with no outgoing transitions is terminal (`SUCCEEDED`, `FAILED`, `CANCELED`). There are two layers of protection:
- **in the domain model:** `Payment.transitionTo()` validates against the table
- **in the database:** a `BEFORE UPDATE` trigger rejects any change to a row that's already terminal, even from a buggy query outside the domain model

Concurrent updates are guarded by **optimistic locking** (`@Version`).

### 3. Webhooks: verify, then dedupe, then apply
- **Authenticity:** an HMAC-SHA256 of the **raw body** with a shared webhook secret is compared to `X-Razorpay-Signature`. Bad or missing signature → `401`, and nothing reaches the database.
- **Exactly-once processing:** Razorpay delivers **at least once**, and it retries with backoff. Each `X-Razorpay-Event-Id` is recorded with `ON CONFLICT DO NOTHING`, so a repeat delivery becomes a no-op.
- **Ordering safety:** `order.paid` moves a payment to `SUCCEEDED`. A late or duplicate event against a terminal payment is logged and ignored, never crashes. `payment.failed` is per attempt (the customer can retry), so it doesn't fail the payment.

### 4. No database transaction around the external call
Holding a DB transaction open while waiting on a payment provider ties up connections and locks for seconds. Instead, the payment is **saved before** the gateway call and **updated after** it. The idempotency key, plus the Razorpay order's `receipt` set to that key, makes the whole sequence safe to retry.

### 5. A gateway behind an interface (ports and adapters)
`PaymentGateway` is an interface, and `RazorpayGateway` is one implementation. Tests swap in a `FakePaymentGateway` (counts calls, can simulate failures), so the core logic is tested without the network.

---

## Tech stack
Java 21 · Spring Boot 4 · Spring Data JPA (Hibernate 7) · PostgreSQL 17 · Flyway migrations · Razorpay Java SDK · JUnit 5 · Testcontainers · Docker Compose

---

## Running locally

**You'll need:** Java 21, Docker, a Razorpay account in **test mode**, and a tunnel for webhooks ([zrok](https://zrok.io), since Razorpay blocks many common tunnel domains).

```bash
docker compose up -d                       # PostgreSQL on :5432
```

Set these environment variables (they are never committed):

| Variable | What it is |
|---|---|
| `RAZORPAY_KEY_ID` | test Key ID (`rzp_test_…`) |
| `RAZORPAY_KEY_SECRET` | test Key Secret |
| `RAZORPAY_WEBHOOK_SECRET` | a secret you choose; the same value goes into the Razorpay webhook settings |

Start the app with the JVM option `-Djava.net.preferIPv4Stack=true` (Razorpay's API IP allowlist is IPv4 only), then:

```bash
# create a payment
curl -i -X POST http://localhost:8080/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-key-001" \
  -d '{"amount":50000,"currency":"inr","customerRef":"cust-1"}'

# run the same command again → the identical response is replayed, no second order
```

**Webhooks:** run `zrok share public localhost:8080` and register `<zrok-url>/webhooks/razorpay` in the Razorpay dashboard (Test Mode, event `order.paid`). Then pay at `http://localhost:8080/checkout.html` with test card `4100 2800 0000 1007`, and the payment becomes `SUCCEEDED`.

---

## Tests

```bash
./gradlew test      # needs Docker: Testcontainers starts a real PostgreSQL
```

32 test methods, against a **real PostgreSQL**, not an in-memory substitute:
- **Concurrency:** 100 threads released at the same instant with the same key → exactly **one** claim succeeds
- **Idempotency:** replay, in-progress `409`, body-mismatch `422`, and a gateway failure that completes the key with `502`, so a retry replays it
- **Duplicate requests charge once:** the fake gateway's call count stays at 1
- **State machine:** the full matrix of allowed and forbidden transitions
- **Webhooks:** valid / forged / missing signatures (`200` / `401` / `401`), missing event id (`400`), `order.paid` → `SUCCEEDED`, a repeated event is ignored

---

## Future work
- **Reconciliation job:** periodically fetch the Razorpay status for payments stuck in `PROCESSING`, in case a webhook is never delivered
- **Stale-lock recovery:** release `IN_PROGRESS` keys whose request crashed mid-flight
- **Key expiry:** enforce `expires_at` (24h) and clean up old keys
- **Refunds:** store the `pay_…` id from webhooks to support refunds
- Input validation (`@Valid`), a global error handler with consistent error JSON, and a Dockerfile for the app itself
