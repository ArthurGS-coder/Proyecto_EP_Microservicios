package com.example.order_service;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE_NAME = "payments.exchange";
    public static final String QUEUE_NAME = "orders.payment-processed";
    public static final String ROUTING_KEY = "payment.processed";

    @Bean
    public TopicExchange paymentsExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue ordersPaymentProcessedQueue() {
        return new Queue(QUEUE_NAME, true);
    }

    @Bean
    public Binding paymentProcessedBinding(Queue ordersPaymentProcessedQueue, TopicExchange paymentsExchange) {
        return BindingBuilder.bind(ordersPaymentProcessedQueue).to(paymentsExchange).with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}