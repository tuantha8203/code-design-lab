package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;

    public CartService(CartRepository cartRepository, ProductRepository productRepository, CouponRepository couponRepository, OrderRepository orderRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.orderRepository = orderRepository;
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

    // CR10: chọn phương thức giao cho cả giỏ
    public void setShippingMethod(String customer, String method) {
        if (!ShippingFee.isKnown(method)) {
            throw new RuntimeException("SHIPPING_METHOD_NOT_FOUND");
        }
        cartRepository.setShippingMethod(customer, method);
    }

    // couponCodes có thể rỗng (không dùng mã), tối đa 1 mã giảm tiền + 1 mã ship
    // trả về {subtotal, discount, shipping, total}
    public long[] showCart(String customer, String[] couponCodes) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new RuntimeException("CART_EMPTY");
        }
        long subtotal = 0;
        int totalQuantity = 0; // CR10: EXPRESS tính phí theo tổng số lượng
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            subtotal += product.getPrice() * item.getQuantity();
            totalQuantity += item.getQuantity();
        }
        // tìm mã, kiểm tra tổ hợp
        List<Coupon> coupons = new ArrayList<>();
        for (String code : couponCodes) {
            Coupon coupon = couponRepository.findByCode(code);
            if (coupon == null) {
                throw new RuntimeException("COUPON_NOT_FOUND");
            }
            coupons.add(coupon);
        }
        if (coupons.size() > 2) {
            throw new RuntimeException("COUPON_COMBINATION_NOT_ALLOWED");
        }
        Coupon moneyCoupon = null;
        Coupon shipCoupon = null;
        for (Coupon coupon : coupons) {
            if (coupon.getType().equals("FREESHIP")) {
                if (shipCoupon != null) {
                    throw new RuntimeException("COUPON_COMBINATION_NOT_ALLOWED");
                }
                shipCoupon = coupon;
            } else {
                if (moneyCoupon != null) {
                    throw new RuntimeException("COUPON_COMBINATION_NOT_ALLOWED");
                }
                moneyCoupon = coupon;
            }
        }

        // mã giảm tiền: kiểm tra luật, tính discount
        long discount = 0;
        if (moneyCoupon != null) {
            if (today().isAfter(moneyCoupon.getExpiresOn())) {
                throw new RuntimeException("COUPON_EXPIRED");
            }
            if (subtotal < moneyCoupon.getMinOrder()) {
                throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
            }
            if (orderRepository.countByCustomerAndCoupon(customer, moneyCoupon.getCode()) > 0) {
                throw new RuntimeException("COUPON_ALREADY_USED");
            }
            if (orderRepository.countByCoupon(moneyCoupon.getCode()) >= moneyCoupon.getMaxUses()) {
                throw new RuntimeException("COUPON_USAGE_LIMIT_REACHED");
            }
            if (moneyCoupon.getType().equals("PERCENT")) {
                // discount chính là số tiền được giảm
                discount = subtotal * moneyCoupon.getValue() / 100;
                // Nếu có maxDiscount và giá trị discount được tính lớn hơn giá trị maxDiscount được phép thì gán lại discount = maxDiscount
                if (moneyCoupon.getMaxDiscount() > 0 && discount > moneyCoupon.getMaxDiscount()) {
                    discount = moneyCoupon.getMaxDiscount();
                }
            } else if (moneyCoupon.getType().equals("FIXED")) {
                discount = moneyCoupon.getValue();
                // Nếu discount mà lớn hơn subtotal thì cho discount = subtotal luôn. Lúc này gọi là đơn hàng 0đ
                if (discount > subtotal) {
                    discount = subtotal;
                }
            } else if (moneyCoupon.getType().equals("BUY2GET1")) {
                for (CartItem item : items) {
                    // Mua 2 tặng 1 nghĩa là
                    // Ví dụ: gía sản phẩm là 100.000VND/sản phẩm
                    // Mua 2 -> 2/3 = 0 -> discount = 0 * price
                    // Mua 3 -> 3/3 = 1 -> discount = 1 * price
                    // Mua 5 -> 5/3 = 1 -> discount = 1 * price
                    // Mua 6 -> 6/3 = 2 -> discount = 2 * price
                    Product product = productRepository.findBySku(item.getSku());
                    discount += (item.getQuantity() / 3) * product.getPrice();
                }
            }
        }

        // mã ship: kiểm tra luật (đơn tối thiểu so với tiền hàng sau khi trừ discount)
        // CR10: phí ship theo phương thức giao của giỏ
        String shippingMethod = cartRepository.findShippingMethod(customer);
        long shipping = ShippingFee.fee(shippingMethod, totalQuantity);
        if (shipCoupon != null) {
            if (today().isAfter(shipCoupon.getExpiresOn())) {
                throw new RuntimeException("COUPON_EXPIRED");
            }
            if (subtotal - discount < shipCoupon.getMinOrder()) {
                throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
            }
            if (orderRepository.countByCustomerAndCoupon(customer, shipCoupon.getCode()) > 0) {
                throw new RuntimeException("COUPON_ALREADY_USED");
            }
            if (orderRepository.countByCoupon(shipCoupon.getCode()) >= shipCoupon.getMaxUses()) {
                throw new RuntimeException("COUPON_USAGE_LIMIT_REACHED");
            }
            shipping = ShippingFee.applyFreeship(shippingMethod, shipping);
        }

        long total = subtotal - discount + shipping;
        return new long[]{subtotal, discount, shipping, total};
    }

    // tách ra để test có thể thay bằng một ngày cố định
    protected LocalDate today() {
        return LocalDate.now();
    }
}
