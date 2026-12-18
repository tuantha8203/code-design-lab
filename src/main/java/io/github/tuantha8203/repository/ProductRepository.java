package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Product;

public interface ProductRepository {

    void insert(Product product);

    Product findBySku(String sku);

    void reduceStock(String sku, int quantity);
}
