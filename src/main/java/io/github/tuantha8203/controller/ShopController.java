package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.Product;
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
        String[] parts = command.split(" ");
        if (parts[0].equals("payment") && parts[1].equals("set")) {
            paymentService.setMode(parts[2]);
            return "OK payment " + parts[2];
        }
        if (parts[0].equals("product") && parts[1].equals("add")) {
            String sku = parts[2];
            String name = parts[3];
            long price = Long.parseLong(parts[4]);
            int stock = Integer.parseInt(parts[5]);
            productService.addProduct(sku, name, price, stock);
            return "OK product " + sku;
        }
        if (parts[0].equals("product") && parts[1].equals("show")) {
            Product product = productService.getProduct(parts[2]);
            if (product == null) {
                return "ERROR PRODUCT_NOT_FOUND";
            }
            return product.getSku() + " " + product.getName() + " " + product.getPrice() + " " + product.getStock();
        }
        throw new UnsupportedOperationException("Chưa làm: " + command);
    }
}
