package com.example.order_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Component
public class PaymentClient {
    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);
    private final RestTemplate restTemplate;
    private final String paymentUrl;

    public PaymentClient(RestTemplate restTemplate,
                         @Value("${payment.url:http://localhost:8083}") String paymentUrl) {
        this.restTemplate = restTemplate;
        this.paymentUrl = paymentUrl;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void requestPayment(Long orderId, Double amount) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String cid = MDC.get("correlationId");
        if (cid != null && !cid.isBlank()) {
            headers.set("X-Correlation-ID", cid);
        }
        Map payload = new HashMap();
        payload.put("orderId", orderId);
        payload.put("amount", amount);
        HttpEntity entity = new HttpEntity(payload, headers);
        log.info("Solicitando cobro a payment-service para orderId={} amount={}", orderId, amount);
        restTemplate.postForEntity(paymentUrl + "/payments", entity, Map.class);
    }
}