package dev.backend.payments.gateway;

import dev.backend.payments.payment.PaymentStatus;

public record GatewayResult(String orderId, PaymentStatus status) {}
