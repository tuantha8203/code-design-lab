package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.ProductRepository;

public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void addProduct(String sku, String name, Money price, int stock) {
        this.productRepository.insert(new Product(sku, name, price, stock));
    }

    // 0 nghĩa là không giới hạn
    public void setLimit(String sku, int maxPerOrder) {
        if (maxPerOrder < 0) {
            throw new ShopException(ErrorCode.INVALID_QUANTITY);
        }
        getProduct(sku);
        productRepository.updateMaxPerOrder(sku, maxPerOrder);
    }

    public Product getProduct(String sku) {
        return this.productRepository.findBySku(sku).orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND));
    }
}
