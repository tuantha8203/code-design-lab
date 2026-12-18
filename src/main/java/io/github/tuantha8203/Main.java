package io.github.tuantha8203;

import io.github.tuantha8203.config.AppConfig;
import io.github.tuantha8203.controller.ShopController;
import io.github.tuantha8203.external.quickpay.QuickPayClient;
import io.github.tuantha8203.infra.*;
import io.github.tuantha8203.repository.*;
import io.github.tuantha8203.service.*;
import io.github.tuantha8203.service.checkout.*;

import java.time.Clock;
import java.util.List;

public class Main {

    private final ShopController controller;

    public Main(String dbUrl) {
        Database database = new Database(dbUrl);
        database.migrate();

        ProductRepository productRepository = new JdbcProductRepository(database);
        CartRepository cartRepository = new JdbcCartRepository(database);
        CustomerRepository customerRepository = new JdbcCustomerRepository(database);
        CouponRepository couponRepository = new JdbcCouponRepository(database);
        // Một object, bốn vai: lưu đơn, đếm lượt dùng mã, đếm đơn của khách, số liệu báo cáo
        JdbcOrderRepository orderRepository = new JdbcOrderRepository(database);

        Clock clock = Clock.systemDefaultZone();
        ShopStatus shopStatus = new ShopStatus();
        PaymentSimulator paymentSimulator = new PaymentSimulator();
        PaymentService paymentService = new PaymentService(List.of(
                new FakePayGateway(paymentSimulator),
                new QuickPayAdapter(new QuickPayClient("shop"), paymentSimulator)));
        Notifier notifier = new ConsoleEmailNotifier();
        CustomerService customerService = new CustomerService(customerRepository);
        ProductService productService = new ProductService(productRepository);
        PricingService pricingService = new PricingService(couponRepository, orderRepository, clock);
        CartService cartService = new CartService(cartRepository, productRepository, pricingService);
        CouponService couponService = new CouponService(couponRepository);
        // Thứ tự trong danh sách là thứ tự báo lỗi cho khách
        CheckoutRules checkoutRules = new CheckoutRules(
                List.of(new ShopOpenRule(shopStatus),
                        new CartNotEmptyRule(),
                        new CustomerNotBlockedRule(customerRepository),
                        new QuantityLimitRule(productRepository),
                        new InStockRule(productRepository)),
                List.of(new FirstOrderLimitRule(orderRepository)));
        OrderService orderService = new OrderService(orderRepository, cartRepository, productRepository, checkoutRules, pricingService, paymentService, notifier, clock);
        ReportService reportService = new ReportService(orderRepository);

        this.controller = new ShopController(productService, cartService, couponService, orderService, reportService, paymentService, paymentSimulator, customerService, shopStatus);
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