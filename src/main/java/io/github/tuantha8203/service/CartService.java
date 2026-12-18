package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.time.LocalDate;
import java.util.List;

public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;

    public CartService(CartRepository cartRepository, ProductRepository productRepository, CouponRepository couponRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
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
        Money subtotal = new Money(0);
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.sku());
            subtotal = subtotal.plus(product.getPrice().times(item.quantity().value()));
        }
        Money discount = new Money(0);
        if (couponCode != null) {
            Coupon coupon = couponRepository.findByCode(couponCode);
            if (coupon == null) {
                throw new RuntimeException("COUPON_NOT_FOUND");
            }
            if (LocalDate.now().isAfter(coupon.getExpiresOn())) {
                throw new RuntimeException("COUPON_EXPIRED");
            }
            if (subtotal.isLessThan(coupon.getMinOrder())) {
                throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
            }
            if (coupon.getType().equals("PERCENT")) {
                // discount chính là số tiền được giảm
                discount = subtotal.percent(coupon.getValue());
                // Có maxDiscount thì không giảm quá maxDiscount (0 nghĩa là không giới hạn)
                if (coupon.getMaxDiscount().amount() > 0) {
                    discount = discount.min(coupon.getMaxDiscount());
                }
            } else if (coupon.getType().equals("FIXED")) {
                // Không giảm quá tạm tính
                discount = new Money(coupon.getValue()).min(subtotal);
            }
        }
        Money shipping = new Money(30000);
        return new PriceBreakdown(subtotal, discount, shipping);
    }


}
