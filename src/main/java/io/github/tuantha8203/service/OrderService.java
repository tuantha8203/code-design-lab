package io.github.tuantha8203.service;

import io.github.tuantha8203.model.*;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.time.LocalDate;
import java.util.List;

public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final PaymentService paymentService;
    private final EmailService emailService;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository, ProductRepository productRepository, CouponRepository couponRepository, PaymentService paymentService, EmailService emailService) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.paymentService = paymentService;
        this.emailService = emailService;
    }

    // couponCode có thể null
    public Order checkout(String customer, String couponCode) {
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
        long discount = 0;
        boolean freeShip = false;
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
            if (orderRepository.countByCustomerAndCoupon(customer, couponCode) > 0) {
                throw new RuntimeException("COUPON_ALREADY_USED");
            }
            if (orderRepository.countByCoupon(couponCode) >= coupon.getMaxUses()) {
                throw new RuntimeException("COUPON_USAGE_LIMIT_REACHED");
            }
            if (coupon.getType().equals("PERCENT")) {
                discount = subtotal * coupon.getValue() / 100;
                if (coupon.getMaxDiscount() > 0 && discount > coupon.getMaxDiscount()) {
                    discount = coupon.getMaxDiscount();
                }
            } else if (coupon.getType().equals("FIXED")) {
                discount = coupon.getValue();
                if (discount > subtotal) {
                    discount = subtotal;
                }
            } else if (coupon.getType().equals("FREESHIP")) {
                freeShip = true;
            } else if (coupon.getType().equals("BUY2GET1")) {
                for (CartItem item : items) {
                    Product product = productRepository.findBySku(item.getSku());
                    discount += (item.getQuantity() / 3) * product.getPrice();
                }
            }
        }

        long shipping = 30000;
        if (freeShip) {
            shipping = 0;
        }
        long total = subtotal - discount + shipping;

        // 4. thanh toán
        if (!paymentService.pay(total)) {
            throw new RuntimeException("PAYMENT_FAILED");
        }

        // 5. lưu đơn
        Order order = new Order(0, customer, "PAID", couponCode, subtotal, discount, shipping, total, LocalDate.now());
        long orderId = orderRepository.insert(order);
        order.setId(orderId);

        // 6. lưu dòng hàng, trừ kho
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            orderRepository.insertLine(new OrderLine(orderId, item.getSku(), item.getQuantity(), product.getPrice()));
            productRepository.reduceStock(item.getSku(), item.getQuantity());
        }

        // 7. xoá giỏ, gửi email
        cartRepository.deleteByCustomer(customer);
        emailService.sendOrderConfirmation(customer, orderId, total);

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
