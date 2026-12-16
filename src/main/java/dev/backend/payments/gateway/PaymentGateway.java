package dev.backend.payments.gateway;

public interface PaymentGateway {
    GatewayResult createPayment(String key, long amount, String currency);
}
