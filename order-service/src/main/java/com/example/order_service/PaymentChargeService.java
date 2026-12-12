package com.example.order_service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentChargeService {
    private static final Logger log = LoggerFactory.getLogger(PaymentChargeService.class);
    private final PaymentClient paymentClient;
    private final OrderRepository orderRepository;

    public PaymentChargeService(PaymentClient paymentClient, OrderRepository orderRepository) {
        this.paymentClient = paymentClient;
        this.orderRepository = orderRepository;
    }

    @CircuitBreaker(name = "paymentService", fallbackMethod = "fallbackPayment")
    public OrderCreateResponse chargeOrder(Order order) {
        paymentClient.requestPayment(order.getId(), order.getTotal());
        return new OrderCreateResponse(order.getId(), order.getTotal(), "PENDIENTE", null);
    }

    public OrderCreateResponse fallbackPayment(Order order, Throwable throwable) {
        log.warn("Ejecutando fallbackPayment() para orderId={} por fallo en payment-service: {}",
                order.getId(), throwable.getMessage());
        order.setStatus("PENDIENTE_PAGO");
        order.setMessage("Pago diferido para reprocesamiento");
        orderRepository.save(order);
        return new OrderCreateResponse(order.getId(), order.getTotal(), "PENDIENTE_PAGO", "Pago diferido para reprocesamiento");
    }
}