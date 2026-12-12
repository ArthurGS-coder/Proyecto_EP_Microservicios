package com.example.order_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final OrderRepository orderRepository;
    private final CatalogClient catalogClient;
    private final PaymentChargeService paymentChargeService;

    public OrderService(OrderRepository orderRepository,
                        CatalogClient catalogClient,
                        PaymentChargeService paymentChargeService) {
        this.orderRepository = orderRepository;
        this.catalogClient = catalogClient;
        this.paymentChargeService = paymentChargeService;
    }

    public OrderCreateResponse createOrder(CreateOrderRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("El pedido debe tener al menos un producto");
        }

        for (CreateOrderRequest.OrderItemRequest item : request.getItems()) {
            if (item.getProductId() == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Datos de item invalidos");
            }
        }

        log.info("Validando solicitud de pedido con {} items", request.getItems().size());
        List<CatalogProduct> catalog = catalogClient.getProducts();
        Map<Long, CatalogProduct> productMap = catalog.stream()
                .collect(Collectors.toMap(CatalogProduct::getId, Function.identity(), (a, b) -> a));

        Order order = new Order();
        order.setStatus("PENDIENTE");
        double total = 0.0;

        for (CreateOrderRequest.OrderItemRequest reqItem : request.getItems()) {
            CatalogProduct product = productMap.get(reqItem.getProductId());
            if (product == null) {
                throw new IllegalArgumentException("Producto no encontrado: " + reqItem.getProductId());
            }
            double unitPrice = product.getPrice();
            total += unitPrice * reqItem.getQuantity();
            order.addItem(new OrderItem(product.getId(), reqItem.getQuantity(), unitPrice));
        }

        order.setTotal(total);
        Order savedOrder = orderRepository.saveAndFlush(order);
        log.info("Pedido creado id={} total={} status=PENDIENTE", savedOrder.getId(), savedOrder.getTotal());

        return paymentChargeService.chargeOrder(savedOrder);
    }

    public Optional<Order> findById(Long id) {
        return orderRepository.findById(id);
    }
}