package com.example.order_service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
class OrderServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentEventConsumer paymentEventConsumer;

    @MockBean
    private CatalogClient catalogClient;

    @MockBean
    private PaymentClient paymentClient;

    @BeforeEach
    void setup() {
        orderRepository.deleteAll();
        when(catalogClient.getProducts()).thenReturn(List.of(
                new CatalogProduct(1L, "Producto A", 30.0),
                new CatalogProduct(2L, "Producto B", 50.0)
        ));
    }

    @Test
    @DisplayName("T-01 y T-02: El pedido nuevo tiene id, estado PENDIENTE y total oficial 110.00")
    void t01_t02_createOrderReturnsPendingAndOfficialTotal() throws Exception {
        doNothing().when(paymentClient).requestPayment(anyLong(), anyDouble());

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":1,\"quantity\":2},{\"productId\":2,\"quantity\":1}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.total").value(110.0))
                .andExpect(jsonPath("$.status").value("PENDIENTE"));
    }

    @Test
    @DisplayName("T-03: Pedido sin items devuelve 400")
    void t03_emptyOrderReturns400() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El pedido debe tener al menos un producto"));
    }

    @Test
    @DisplayName("T-05: Producto inexistente devuelve 400")
    void t05_unknownProductReturns400() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":999,\"quantity\":1}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("T-06: Catalogo caido devuelve 503 y no guarda el pedido")
    void t06_catalogDownReturns503AndDoesNotPersist() throws Exception {
        when(catalogClient.getProducts()).thenThrow(new CatalogUnavailableException("Catalogo no disponible"));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":1,\"quantity\":1}]}"))
                .andExpect(status().isServiceUnavailable());

        assertEquals(0, orderRepository.count());
    }

    @Test
    @DisplayName("T-07: Pedido inexistente devuelve 404")
    void t07_orderNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/orders/9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("T-09: Fallo de Pagos activa fallback PENDIENTE_PAGO (201) y evento actualiza a PAGADO")
    void t09_paymentFailureFallbackAndEventUpdate() throws Exception {
        doThrow(new ResourceAccessException("Connection refused"))
                .when(paymentClient).requestPayment(anyLong(), anyDouble());

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":1,\"quantity\":2},{\"productId\":2,\"quantity\":1}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(110.0))
                .andExpect(jsonPath("$.status").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.message").value("Pago diferido para reprocesamiento"));

        Order saved = orderRepository.findAll().get(0);
        assertEquals("PENDIENTE_PAGO", saved.getStatus());

        PaymentProcessedEvent event = new PaymentProcessedEvent();
        event.setOrderId(saved.getId());
        event.setPaymentId(1L);
        event.setStatus("APROBADO");
        event.setCorrelationId("test-cid-123");

        paymentEventConsumer.handlePaymentProcessed(event);

        Order updated = orderRepository.findById(saved.getId()).orElseThrow();
        assertEquals("PAGADO", updated.getStatus());
    }
}