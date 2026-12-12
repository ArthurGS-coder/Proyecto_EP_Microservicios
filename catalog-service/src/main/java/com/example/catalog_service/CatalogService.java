package com.example.catalog_service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class CatalogService {
    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);
    private final ProductRepository productRepository;

    public CatalogService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @PostConstruct
    public void initData() {
        if (productRepository.count() == 0) {
            productRepository.save(new Product("Producto A", 30.0));
            productRepository.save(new Product("Producto B", 50.0));
        }
    }

    public List<Product> findAll() {
        log.info("Consultando listado oficial de productos");
        return productRepository.findAll();
    }

    public Optional<Product> findById(Long id) {
        log.info("Consultando detalle de producto id={}", id);
        return productRepository.findById(id);
    }
}