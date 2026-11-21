package com.example.order_service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {

    @Value("${CATALOG_URL:http://localhost:8082}")
    private String catalogUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @PostMapping
    public ResponseEntity<?> createOrder(@RequestBody Map<String, Object> payload) {
        List<?> items = (List<?>) payload.get("items");

        if (items == null || items.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El pedido debe tener al menos un producto"));
        }

        // Llamada real al otro microservicio (catalog-service)
        System.out.println(">>> [ORDER-SERVICE] Consultando catálogo en: " + catalogUrl + "/catalog");
        List<?> productosCatalogo = restTemplate.getForObject(catalogUrl + "/catalog", List.class);
        System.out.println(">>> [ORDER-SERVICE] Productos recibidos del catálogo: " + (productosCatalogo != null ? productosCatalogo.size() : 0));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "id", 1,
                        "status", "PENDIENTE",
                        "total", 130.00,
                        "catalogoConsultado", productosCatalogo
                ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getOrder(@PathVariable int id) {
        return ResponseEntity.ok(Map.of(
                "id", id,
                "status", "PENDIENTE",
                "total", 130.00,
                "items", Arrays.asList(
                        Map.of("productId", 1, "quantity", 2, "unitPrice", 30.00),
                        Map.of("productId", 2, "quantity", 1, "unitPrice", 50.00)
                )
        ));
    }
}