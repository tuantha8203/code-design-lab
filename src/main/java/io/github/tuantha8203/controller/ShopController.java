package io.github.tuantha8203.controller;

import io.github.tuantha8203.service.*;

public class ShopController {

    private final ProductService productService;
    private final CartService cartService;
    private final CouponService couponService;
    private final OrderService orderService;
    private final ReportService reportService;
    private final PaymentService paymentService;

    public ShopController(ProductService productService, CartService cartService, CouponService couponService, OrderService orderService, ReportService reportService, PaymentService paymentService) {
        this.productService = productService;
        this.cartService = cartService;
        this.couponService = couponService;
        this.orderService = orderService;
        this.reportService = reportService;
        this.paymentService = paymentService;
    }

    public String handle(String command) {
        throw new UnsupportedOperationException("Chưa làm: " + command);
    }
}
