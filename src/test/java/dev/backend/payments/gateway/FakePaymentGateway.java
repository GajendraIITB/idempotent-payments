package dev.backend.payments.gateway;

import dev.backend.payments.payment.PaymentStatus;

public class FakePaymentGateway implements PaymentGateway {
    private int callCount = 0;
    public int getCallCount() {
        return this.callCount;
    }

    @Override
    public GatewayResult createPayment(String key, long amount, String currency) {
        callCount++;
        return new GatewayResult("order_fake_" + key, PaymentStatus.PROCESSING);
    }
}
