package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.config.Hmac;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/** Razorpay integration, with a mock mode for local development. */
@Component
public class PaymentGateway {
    private final boolean mock;
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;
    private final RestClient client;

    public PaymentGateway(@Value("${app.payment.mode}") String mode,
                          @Value("${app.payment.razorpay.key-id}") String keyId,
                          @Value("${app.payment.razorpay.key-secret}") String keySecret,
                          @Value("${app.payment.razorpay.webhook-secret}") String webhookSecret) {
        if (!mode.equals("mock") && !mode.equals("razorpay"))
            throw new IllegalStateException("app.payment.mode must be mock or razorpay");
        this.mock = mode.equals("mock");
        if (!mock && (keyId.isBlank() || keySecret.isBlank()))
            throw new IllegalStateException("Razorpay key id and secret are required");
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(15_000);
        this.client = RestClient.builder().requestFactory(factory).baseUrl("https://api.razorpay.com/v1").build();
    }

    public String mode() { return mock ? "mock" : "razorpay"; }
    public String keyId() { return keyId; }

    public static long paise(BigDecimal rupees) {
        return rupees.movePointRight(2).longValueExact();
    }

    public String createOrder(BigDecimal amount, String receipt) {
        if (mock) return "order_mock_" + UUID.randomUUID().toString().replace("-", "");
        try {
            return post("/orders", Map.of("amount", paise(amount), "currency", "INR", "receipt", receipt));
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment gateway is unavailable, please retry");
        }
    }

    public boolean validPayment(String orderId, String paymentId, String signature) {
        if (mock) return paymentId.startsWith("pay_mock_");
        return Hmac.matches(Hmac.hex(keySecret, orderId + "|" + paymentId), signature);
    }

    public boolean validWebhook(String rawBody, String signature) {
        return !mock && !webhookSecret.isBlank() && Hmac.matches(Hmac.hex(webhookSecret, rawBody), signature);
    }

    /** Throws RestClientException on failure; the caller decides whether a retry is safe. */
    public String refund(String paymentId, BigDecimal amount) {
        if (mock) return "rfnd_mock_" + UUID.randomUUID().toString().replace("-", "");
        return post("/payments/" + paymentId + "/refund", Map.of("amount", paise(amount)));
    }

    private String post(String path, Map<String, Object> body) {
        Map<?, ?> response = client.post().uri(path)
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
        if (response == null || response.get("id") == null) throw new RestClientException("Empty gateway response");
        return response.get("id").toString();
    }
}
