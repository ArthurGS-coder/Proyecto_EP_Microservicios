package com.example.order_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import java.util.Arrays;
import java.util.List;

@Component
public class CatalogClient {
    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);
    private final RestTemplate restTemplate;
    private final String catalogUrl;

    public CatalogClient(RestTemplate restTemplate,
                         @Value("${catalog.url:http://localhost:8082}") String catalogUrl) {
        this.restTemplate = restTemplate;
        this.catalogUrl = catalogUrl;
    }

    public List<CatalogProduct> getProducts() {
        try {
            HttpHeaders headers = new HttpHeaders();
            String cid = MDC.get("correlationId");
            if (cid != null && !cid.isBlank()) {
                headers.set("X-Correlation-ID", cid);
            }
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<CatalogProduct[]> response = restTemplate.exchange(
                    catalogUrl + "/catalog", HttpMethod.GET, entity, CatalogProduct[].class);
            CatalogProduct[] body = response.getBody();
            return body != null ? Arrays.asList(body) : List.of();
        } catch (RestClientException ex) {
            log.error("Error consultando catalog-service: {}", ex.getMessage());
            throw new CatalogUnavailableException("Catalogo no disponible");
        }
    }
}