package dev.backend.payments.gateway;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RazorpayGateway implements PaymentGateway {
    private final RazorpayClient client;
    public RazorpayGateway(@Value("${razorpay.key-id}") String keyId, @Value("${razorpay.key-secret}") String keySecret) throws RazorpayException {
        this.client = new RazorpayClient(keyId, keySecret);
    }

    @Override
    public GatewayResult createPayment(String key, long amount, String currency) {
        throw new UnsupportedOperationException("TODO");
    }
}
