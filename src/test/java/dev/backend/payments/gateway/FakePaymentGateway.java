package dev.backend.payments.gateway;

import dev.backend.payments.payment.PaymentStatus;

public class FakePaymentGateway implements PaymentGateway {
    int callCount = 0;

    @Override
    public GatewayResult createPayment(String key, long amount, String currency) {
        callCount++;
        return new GatewayResult("pi_fake_" + key, PaymentStatus.PROCESSING);
    }
}
