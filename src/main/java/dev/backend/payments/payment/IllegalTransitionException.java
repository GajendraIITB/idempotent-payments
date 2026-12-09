package dev.backend.payments.payment;

public class IllegalTransitionException extends RuntimeException {
    private final PaymentStatus from, to;
    public IllegalTransitionException(PaymentStatus from, PaymentStatus to) {
        super("Illegal payment transition: " + from + " -> " + to);
        this.from = from;
        this.to = to;
    }

    public PaymentStatus getFrom() {
        return from;
    }

    public PaymentStatus getTo() {
        return to;
    }
}
