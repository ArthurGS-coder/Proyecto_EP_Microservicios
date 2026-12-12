package com.example.payment_service;

public class PaymentProcessedEvent {
    private Long orderId;
    private Long paymentId;
    private String status;
    private String correlationId;

    public PaymentProcessedEvent() {}

    public PaymentProcessedEvent(Long orderId, Long paymentId, String status, String correlationId) {
        this.orderId = orderId;
        this.paymentId = paymentId;
        this.status = status;
        this.correlationId = correlationId;
    }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
}