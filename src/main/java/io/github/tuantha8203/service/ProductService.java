package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.ProductRepository;

public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void addProduct(String sku, String name, long price, int stock) {
        this.productRepository.insert(new Product(sku, name, price, stock));
    }

    public Product getProduct(String sku) {
        return this.productRepository.findBySku(sku);
    }

    // CR11: giới hạn số lượng của một SKU trong một đơn; 0 = bỏ giới hạn
    public void setLimit(String sku, int maxPerOrder) {
        if (this.productRepository.findBySku(sku) == null) {
            throw new RuntimeException("PRODUCT_NOT_FOUND");
        }
        this.productRepository.updateMaxPerOrder(sku, maxPerOrder);
    }

    // CR8: số câu SELECT thật sự chạy vào bảng products
    public int productQueries() {
        return this.productRepository.getQueryCount();
    }

    // CR8
    public void resetStats() {
        this.productRepository.resetQueryCount();
    }
}