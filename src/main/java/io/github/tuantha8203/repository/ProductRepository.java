package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Product;

import java.util.Optional;

public interface ProductRepository {

    void insert(Product product);

    Optional<Product> findBySku(String sku);

    void reduceStock(String sku, int quantity);

    void increaseStock(String sku, int quantity);

    void updateMaxPerOrder(String sku, int maxPerOrder);
}
