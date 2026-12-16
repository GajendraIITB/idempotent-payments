package dev.backend.payments.payment;

public record CreatePaymentRequest(long amount, String currency, String customerRef) {
}
