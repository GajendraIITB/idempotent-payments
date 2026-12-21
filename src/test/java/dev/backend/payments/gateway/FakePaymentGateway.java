package dev.backend.payments.gateway;

import dev.backend.payments.payment.PaymentStatus;

public class FakePaymentGateway implements PaymentGateway {
    private int callCount = 0;
    private boolean shouldFail = false;
    public void setShouldFail(boolean shouldFail) {
        this.shouldFail = shouldFail;
    }
    public int getCallCount() {
        return this.callCount;
    }

    @Override
    public GatewayResult createPayment(String key, long amount, String currency) {
        callCount++;
        if(shouldFail) {
            throw new IllegalStateException("Simulated gateway failure");
        }
        return new GatewayResult("order_fake_" + key, PaymentStatus.PROCESSING);
    }
}
