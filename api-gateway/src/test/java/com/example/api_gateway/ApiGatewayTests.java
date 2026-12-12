package com.example.api_gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class ApiGatewayTests {

    private static HttpServer mockOrderServer;
    private static String receivedCorrelationId;

    @Autowired
    private WebTestClient webTestClient;

    @BeforeAll
    static void startMockBackend() throws IOException {
        mockOrderServer = HttpServer.create(new InetSocketAddress(0), 0);
        mockOrderServer.createContext("/orders", exchange -> {
            receivedCorrelationId = exchange.getRequestHeaders().getFirst("X-Correlation-ID");
            byte[] resp = "{\"id\":1,\"total\":110.0,\"status\":\"PENDIENTE\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(201, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        mockOrderServer.start();
    }

    @AfterAll
    static void stopMockBackend() {
        if (mockOrderServer != null) {
            mockOrderServer.stop(0);
        }
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("ORDER_URL", () -> "http://localhost:" + mockOrderServer.getAddress().getPort());
    }

    @Test
    @DisplayName("T-10: Enruta /api/orders/** y genera o conserva X-Correlation-ID")
    void t10_routesOrdersAndPropagatesCorrelationId() {
        webTestClient.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"items\":[{\"productId\":1,\"quantity\":2},{\"productId\":2,\"quantity\":1}]}")
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().exists("X-Correlation-ID")
                .expectBody()
                .jsonPath("$.total").isEqualTo(110.0)
                .jsonPath("$.status").isEqualTo("PENDIENTE");

        assertNotNull(receivedCorrelationId);

        webTestClient.post()
                .uri("/api/orders")
                .header("X-Correlation-ID", "custom-cid-999")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"items\":[{\"productId\":1,\"quantity\":1}]}")
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().valueEquals("X-Correlation-ID", "custom-cid-999");

        assertEquals("custom-cid-999", receivedCorrelationId);
    }
}