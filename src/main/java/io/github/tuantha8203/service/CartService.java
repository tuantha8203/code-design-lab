package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.util.List;

public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    public CartService(CartRepository cartRepository, ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
    }

    public void addToCart(String customer, String sku, int quantity) {
        Product product = productRepository.findBySku(sku);
        if (product == null) {
            throw new RuntimeException("PRODUCT_NOT_FOUND");
        }
        int alreadyInCart = cartRepository.findQuantity(customer, sku);
        if (alreadyInCart + quantity > product.getStock()) {
            throw new RuntimeException("OUT_OF_STOCK");
        }
        cartRepository.addQuantity(customer, sku, quantity);
    }

    public void removeFromCart(String customer, String sku) {
        cartRepository.delete(customer, sku);
    }

    // trả về {subtotal, discount, shipping, total}
    public long[] showCart(String customer) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new RuntimeException("CART_EMPTY");
        }
        long subtotal = 0;
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            subtotal += product.getPrice() * item.getQuantity();
        }
        long discount = 0;
        long shipping = 30000;
        long total = subtotal - discount + shipping;
        return new long[]{subtotal, discount, shipping, total};
    }
}
