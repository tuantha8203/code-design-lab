package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.Product;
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

    // couponCode có thể null (không dùng mã)
    // trả về {subtotal, discount, shipping, total}
    public long[] showCart(String customer, String couponCode) {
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
        if (couponCode != null) {
            Coupon coupon = couponRepository.findByCode(couponCode);
            if (coupon == null) {
                throw new RuntimeException("COUPON_NOT_FOUND");
            }
            if (LocalDate.now().isAfter(coupon.getExpiresOn())) {
                throw new RuntimeException("COUPON_EXPIRED");
            }
            if (subtotal < coupon.getMinOrder()) {
                throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
            }
            if (coupon.getType().equals("PERCENT")) {
                // discount chính là số tiền được giảm
                discount = subtotal * coupon.getValue() / 100;
                // Nếu có maxDiscount và giá trị discount được tính lớn hơn giá trị maxDiscount được phép thì gán lại discount = maxDiscount
                if (coupon.getMaxDiscount() > 0 && discount > coupon.getMaxDiscount()) {
                    discount = coupon.getMaxDiscount();
                }
            } else if (coupon.getType().equals("FIXED")) {
                discount = coupon.getValue();
                // Nếu discount mà lớn hơn subtotal thì cho discount = subtotal luôn. Lúc này gọi là đơn hàng 0đ
                if (discount > subtotal) {
                    discount = subtotal;
                }
            }
        }
        long shipping = 30000;
        long total = subtotal - discount + shipping;
        return new long[]{subtotal, discount, shipping, total};
    }


}
