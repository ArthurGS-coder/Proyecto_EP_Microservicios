package com.example.order_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);
    private final OrderRepository orderRepository;

    public PaymentEventConsumer(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_NAME)
    public void handlePaymentProcessed(PaymentProcessedEvent event) {
        if (event == null || event.getOrderId() == null) {
            return;
        }
        if (event.getCorrelationId() != null && !event.getCorrelationId().isBlank()) {
            MDC.put("correlationId", event.getCorrelationId());
        }
        try {
            orderRepository.findById(event.getOrderId()).ifPresent(order -> {
                String newStatus = "APROBADO".equalsIgnoreCase(event.getStatus()) ? "PAGADO" : "CANCELADO";
                order.setStatus(newStatus);
                order.setMessage(null);
                orderRepository.save(order);
                log.info("Evento PaymentProcessedEvent consumido: orderId={} nuevoEstado={}", order.getId(), newStatus);
            });
        } finally {
            MDC.clear();
        }
    }
}