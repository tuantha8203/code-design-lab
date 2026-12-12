package io.github.tuantha8203.service;

import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.ProductRepository;

public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    public CartService(CartRepository cartRepository, ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
    }
}
