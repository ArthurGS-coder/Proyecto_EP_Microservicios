package com.example.payment_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final PaymentRepository paymentRepository;
    private final RabbitTemplate rabbitTemplate;
    private final double maxAmount;

    public PaymentService(PaymentRepository paymentRepository,
                          RabbitTemplate rabbitTemplate,
                          @Value("${payment.max-amount:1000.0}") double maxAmount) {
        this.paymentRepository = paymentRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.maxAmount = maxAmount;
    }

    public Payment processPayment(PaymentRequest request) {
        if (request == null || request.getOrderId() == null || request.getAmount() == null || request.getAmount() <= 0) {
            throw new IllegalArgumentException("Datos de pago invalidos");
        }

        String status = request.getAmount() <= maxAmount ? "APROBADO" : "RECHAZADO";
        Payment saved = paymentRepository.save(new Payment(request.getOrderId(), request.getAmount(), status));
        log.info("Pago registrado id={} orderId={} amount={} status={}", saved.getId(), saved.getOrderId(), saved.getAmount(), saved.getStatus());

        String cid = MDC.get("correlationId");
        PaymentProcessedEvent event = new PaymentProcessedEvent(saved.getOrderId(), saved.getId(), saved.getStatus(), cid);
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_NAME, RabbitConfig.ROUTING_KEY, event);
        log.info("Evento PaymentProcessedEvent publicado para orderId={} status={}", saved.getOrderId(), saved.getStatus());

        return saved;
    }

    public Optional<Payment> findByOrderId(Long orderId) {
        return paymentRepository.findFirstByOrderIdOrderByIdDesc(orderId);
    }
}