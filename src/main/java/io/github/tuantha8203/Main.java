package io.github.tuantha8203;

import io.github.tuantha8203.config.AppConfig;
import io.github.tuantha8203.controller.ShopController;
import io.github.tuantha8203.repository.*;
import io.github.tuantha8203.service.*;

public class Main {

    private final ShopController controller;

    public Main(String dbUrl) {
        Database database = new Database(dbUrl);
        database.migrate();

        ProductRepository productRepository = new ProductRepository(database);
        CartRepository cartRepository = new CartRepository(database);
        CouponRepository couponRepository = new CouponRepository(database);
        OrderRepository orderRepository = new OrderRepository(database);

        PaymentService paymentService = new PaymentService();
        EmailService emailService = new EmailService();
        ProductService productService = new ProductService(productRepository);
        PricingService pricingService = new PricingService(couponRepository, orderRepository);
        CartService cartService = new CartService(cartRepository, productRepository, pricingService);
        CouponService couponService = new CouponService(couponRepository);
        OrderService orderService = new OrderService(orderRepository, cartRepository, productRepository, pricingService, paymentService, emailService);
        ReportService reportService = new ReportService(orderRepository);

        this.controller = new ShopController(productService, cartService, couponService, orderService, reportService, paymentService);
    }

    static void main() {
        Main app = new Main(AppConfig.dbUrl());
        IO.println("code-design-lab. Gõ lệnh, 'exit' để thoát.");

        while (true) {
            String line = IO.readln("> ");
            if (line == null || line.trim().equals("exit")) {
                break;
            }
            if (line.isBlank()) {
                continue;
            }
            IO.println(app.handle(line.trim()));
        }
    }

    public String handle(String command) {
        return controller.handle(command);
    }
}