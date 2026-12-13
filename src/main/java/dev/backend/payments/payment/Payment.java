package dev.backend.payments.payment;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="payments")
public class Payment {
    @Id
    private UUID id;
    private String idempotencyKey;
    private String stripePaymentIntentId;
    private long amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private String customerRef;

    @Version
    private long version;

    private Instant createdAt;
    private Instant updatedAt;

    protected Payment() {}

    public Payment(String idempotencyKey, long amount, String currency, String customerRef) {
        this.idempotencyKey = idempotencyKey;
        this.amount = amount;
        this.currency = currency;
        this.customerRef = customerRef;
        this.id = UUID.randomUUID();
        this.status = PaymentStatus.CREATED;

        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void transitionTo(PaymentStatus newStatus) {
        PaymentStateMachine.validateTransition(this.status, newStatus);
        this.status = newStatus;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }

    public String getIdempotencyKey() { return idempotencyKey; }

    public String getStripePaymentIntentId() { return stripePaymentIntentId; }

    public long getAmount() { return amount; }

    public String getCurrency() { return currency; }

    public PaymentStatus getStatus() { return status; }

    public String getCustomerRef() { return customerRef; }

    public long getVersion() { return version; }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }


    public void attachStripePaymentIntentId(String stripePaymentIntentId) {
        if (this.stripePaymentIntentId != null) {
            throw new IllegalStateException("Payment " + id + " is already linked to Stripe PaymentIntent " + this.stripePaymentIntentId);
        }

        this.stripePaymentIntentId = stripePaymentIntentId;
        this.updatedAt = Instant.now();
    }
}
