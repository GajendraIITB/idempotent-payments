package dev.backend.payments.payment;

import java.util.UUID;

public record PaymentResponse(UUID id, String status, long amount, String currency, String stripePaymentIntentId) {
}
