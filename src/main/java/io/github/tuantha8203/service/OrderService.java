package io.github.tuantha8203.service;

import io.github.tuantha8203.model.*;
import io.github.tuantha8203.repository.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final PaymentService paymentService;
    private final EmailService emailService;
    private final SmsService smsService;
    private final CustomerRepository customerRepository;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository, ProductRepository productRepository, CouponRepository couponRepository, PaymentService paymentService, EmailService emailService, SmsService smsService, CustomerRepository customerRepository) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.paymentService = paymentService;
        this.emailService = emailService;
        this.smsService = smsService;
        this.customerRepository = customerRepository;
    }

    // couponCodes có thể rỗng (không dùng mã), tối đa 1 mã giảm tiền + 1 mã ship
    public Order checkout(String customer, String[] couponCodes) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new RuntimeException("CART_EMPTY");
        }

        long subtotal = 0;
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            if (product.getStock() < item.getQuantity()) {
                throw new RuntimeException("OUT_OF_STOCK");
            }
            subtotal += product.getPrice() * item.getQuantity();
        }

        // 3. kiểm tra mã và tính discount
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

        // 4. mã giảm tiền: kiểm tra luật, tính discount
        long discount = 0;
        if (moneyCoupon != null) {
            if (LocalDate.now().isAfter(moneyCoupon.getExpiresOn())) {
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
                discount = subtotal * moneyCoupon.getValue() / 100;
                if (moneyCoupon.getMaxDiscount() > 0 && discount > moneyCoupon.getMaxDiscount()) {
                    discount = moneyCoupon.getMaxDiscount();
                }
            } else if (moneyCoupon.getType().equals("FIXED")) {
                discount = moneyCoupon.getValue();
                if (discount > subtotal) {
                    discount = subtotal;
                }
            } else if (moneyCoupon.getType().equals("BUY2GET1")) {
                for (CartItem item : items) {
                    Product product = productRepository.findBySku(item.getSku());
                    discount += (item.getQuantity() / 3) * product.getPrice();
                }
            }
        }

        long shipping = 30000;
        if (shipCoupon != null) {
            if (LocalDate.now().isAfter(shipCoupon.getExpiresOn())) {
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
            shipping = 0;
        }
        long total = subtotal - discount + shipping;

        // 4. thanh toán
        if (!paymentService.pay(total)) {
            throw new RuntimeException("PAYMENT_FAILED");
        }

        // 5. lưu đơn
        Order order = new Order(0, customer, "PAID", null, subtotal, discount, shipping, total, LocalDate.now());
        long orderId = orderRepository.insert(order);
        order.setId(orderId);

        // 6. lưu dòng hàng, trừ kho
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            orderRepository.insertLine(new OrderLine(orderId, item.getSku(), item.getQuantity(), product.getPrice()));
            productRepository.reduceStock(item.getSku(), item.getQuantity());
        }

        // lưu các mã đã dùng
        if (moneyCoupon != null) {
            orderRepository.insertCoupon(orderId, moneyCoupon.getCode(), discount);
        }
        if (shipCoupon != null) {
            orderRepository.insertCoupon(orderId, shipCoupon.getCode(), 0);
        }

        // 7. xoá giỏ, gửi email
        cartRepository.deleteByCustomer(customer);
        // cộng điểm thưởng: mỗi 10.000đ được 1 điểm
        customerRepository.addPoints(customer, total / 10000);

        // thông báo: mỗi việc một try / catch, lỗi không được làm hỏng đơn
        try {
            emailService.sendOrderConfirmation(customer, orderId, total);
        } catch (RuntimeException e) {
            System.err.println("[LOG] gửi email thất bại cho đơn #" + orderId + ": " + e.getMessage());
        }
        try {
            smsService.sendOrderConfirmation(customer, orderId, total);
        } catch (RuntimeException e) {
            System.err.println("[LOG] gửi SMS thất bại cho đơn #" + orderId + ": " + e.getMessage());
        }

        return order;
    }

    public void shipOrder(long id) {
        Order order = orderRepository.findById(id);
        if (order == null) {
            throw new RuntimeException("ORDER_NOT_FOUND");
        }
        orderRepository.updateStatus(id, "SHIPPING");
    }

    public void completeOrder(long id) {
        Order order = orderRepository.findById(id);
        if (order == null) {
            throw new RuntimeException("ORDER_NOT_FOUND");
        }
        orderRepository.updateStatus(id, "COMPLETED");
    }

    public Order getOrder(long id) {
        return orderRepository.findById(id);
    }
}
