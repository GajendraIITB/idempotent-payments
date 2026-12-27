package dev.backend.payments.webhook;

import dev.backend.payments.TestcontainersConfiguration;
import dev.backend.payments.gateway.FakeGatewayConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, FakeGatewayConfig.class})
public class WebhookControllerTest {
    @Autowired
    MockMvc mockmvc;

    private static String sign(String body, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void validSignatureReturn200() throws Exception {
        String body = "{\"event\":\"order.paid\",\"payload\":{\"payment\":{\"entity\":{\"order_id\":\"order_unknown\"}}}}";
        mockmvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON)
                .header("X-Razorpay-Signature", sign(body, "test_webhook_secret"))
                .header("X-Razorpay-Event-Id", "evt_" + UUID.randomUUID())
                .content(body)).andExpect(status().isOk());
    }

    @Test
    void forgedSignatureReturns401() throws Exception {
        String body = "{\"event\":\"order.paid\",\"payload\":{\"payment\":{\"entity\":{\"order_id\":\"order_unknown\"}}}}";
        mockmvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON).header("X-Razorpay-Signature", sign(body, "fake_test_webhook_secret")).header("X-Razorpay-Event-Id", "evt_" + UUID.randomUUID()).content(body)).andExpect(status().isUnauthorized());
    }

    @Test
    void missingSignatureReturns401() throws Exception {
        String body = "{\"event\":\"order.paid\",\"payload\":{\"payment\":{\"entity\":{\"order_id\":\"order_unknown\"}}}}";

        mockmvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON).header("X-Razorpay-Event-Id", "evt_" + UUID.randomUUID()).content(body)).andExpect(status().isUnauthorized());
    }

    @Test
    void missingEventIdReturns400() throws Exception {
        String body = "{\"event\":\"order.paid\",\"payload\":{\"payment\":{\"entity\":{\"order_id\":\"order_unknown\"}}}}";

        mockmvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON).header("X-Razorpay-Signature", sign(body, "test_webhook_secret")).content(body)).andExpect(status().isBadRequest());
    }
}
