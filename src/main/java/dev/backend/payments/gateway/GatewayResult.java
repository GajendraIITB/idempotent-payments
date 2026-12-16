package dev.backend.payments.gateway;

import dev.backend.payments.payment.PaymentStatus;

public record GatewayResult(String paymentIntentId, PaymentStatus status) {}
