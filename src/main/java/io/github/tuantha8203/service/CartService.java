package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.util.ArrayList;
import java.util.List;

public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final PricingService pricingService;

    public CartService(CartRepository cartRepository, ProductRepository productRepository, PricingService pricingService) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.pricingService = pricingService;
    }

    public void addToCart(String customer, String sku, Quantity quantity) {
        Product product = productRepository.findBySku(sku);
        if (product == null) {
            throw new RuntimeException("PRODUCT_NOT_FOUND");
        }
        int alreadyInCart = cartRepository.findQuantity(customer, sku);
        if (alreadyInCart + quantity.value() > product.getStock()) {
            throw new RuntimeException("OUT_OF_STOCK");
        }
        cartRepository.addQuantity(customer, sku, quantity);
    }

    public void removeFromCart(String customer, String sku) {
        cartRepository.delete(customer, sku);
    }

    // couponCode có thể null (không dùng mã)
    public PriceBreakdown showCart(String customer, CouponCode couponCode) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new RuntimeException("CART_EMPTY");
        }
        List<OrderLine> lines = new ArrayList<>();
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.sku());
            lines.add(new OrderLine(item.sku(), item.quantity(), product.getPrice()));
        }
        return pricingService.price(customer, lines, couponCode);
    }
}
