package io.github.tuantha8203.service;

import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ProductRepository;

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
}
