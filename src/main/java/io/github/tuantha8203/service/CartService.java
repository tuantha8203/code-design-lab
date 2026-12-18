package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.PricingInput;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.model.ShippingMethod;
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
        Product product = findProduct(sku);
        int alreadyInCart = cartRepository.findQuantity(customer, sku);
        if (alreadyInCart + quantity.value() > product.getStock()) {
            throw new ShopException(ErrorCode.OUT_OF_STOCK);
        }
        cartRepository.addQuantity(customer, sku, quantity);
    }

    public void removeFromCart(String customer, String sku) {
        cartRepository.delete(customer, sku);
    }

    public void setShippingMethod(String customer, ShippingMethod method) {
        cartRepository.setShippingMethod(customer, method);
    }

    // couponCodes rỗng nghĩa là không dùng mã
    public PriceBreakdown showCart(String customer, List<CouponCode> couponCodes) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new ShopException(ErrorCode.CART_EMPTY);
        }
        List<OrderLine> lines = new ArrayList<>();
        for (CartItem item : items) {
            Product product = findProduct(item.sku());
            lines.add(new OrderLine(item.sku(), item.quantity(), product.getPrice()));
        }
        return pricingService.price(customer, new PricingInput(lines, cartRepository.findShippingMethod(customer)), couponCodes).price();
    }

    private Product findProduct(String sku) {
        return productRepository.findBySku(sku).orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND));
    }
}
