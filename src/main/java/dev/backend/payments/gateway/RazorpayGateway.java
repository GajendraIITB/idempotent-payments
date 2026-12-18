package dev.backend.payments.gateway;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import dev.backend.payments.payment.PaymentStatus;
import org.json.JSONObject;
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
        JSONObject request = new JSONObject();
        request.put("amount", amount);
        request.put("currency", currency.toUpperCase());
        request.put("receipt", key);

        try {
            Order order = client.orders.create(request);
            String orderId = order.get("id");

            return new GatewayResult(orderId, PaymentStatus.PROCESSING);
        } catch(RazorpayException ex) {
            throw new IllegalStateException("Razorpay order creation failed", ex);
        }
    }
}
