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

        CallLog callLog = new CallLog();
        ProductQueryStats productQueryStats = new ProductQueryStats();

        ProductRepository productRepository = new CachingProductRepository(
                new CountingProductRepository(new JdbcProductRepository(database), productQueryStats));
        CartRepository cartRepository = new JdbcCartRepository(database);
        CustomerRepository customerRepository = new JdbcCustomerRepository(database);
        CouponRepository couponRepository = new JdbcCouponRepository(database);
        // Một object, bốn vai: lưu đơn, đếm lượt dùng mã, đếm đơn của khách, số liệu báo cáo
        JdbcOrderRepository orderRepository = new JdbcOrderRepository(database);

        Clock clock = Clock.systemDefaultZone();
        ShopStatus shopStatus = new ShopStatus();
        PaymentSimulator paymentSimulator = new PaymentSimulator();
        FakePayGateway fakePay = new FakePayGateway(paymentSimulator);
        QuickPayAdapter quickPay = new QuickPayAdapter(new QuickPayClient("shop"), paymentSimulator);
        // QuickPay không hoàn tiền được nên không có trong danh sách thứ hai
        PaymentService paymentService = new PaymentService(
                List.of(withLogAndRetry(fakePay, callLog), withLogAndRetry(quickPay, callLog)),
                List.of(new RetryingRefund(new LoggingRefund(fakePay, callLog))));
        SmsSimulator smsSimulator = new SmsSimulator();
        // Những việc phụ sau khi đơn thay đổi, chạy theo thứ tự này
        OrderEvents orderEvents = new OrderEvents(List.of(
                new LoyaltyPointsListener(customerRepository),
                new NotificationListener(new LoggingNotifier(new ConsoleEmailNotifier(), "EMAIL", callLog)),
                new NotificationListener(new RetryingNotifier(new LoggingNotifier(new ConsoleSmsNotifier(smsSimulator), "SMS", callLog)))));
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
        OrderService orderService = new OrderService(orderRepository, cartRepository, productRepository, checkoutRules, pricingService, paymentService, orderEvents, clock);
        ReportService reportService = new ReportService(orderRepository);

        this.controller = new ShopController(productService, cartService, couponService, orderService, reportService, paymentService, paymentSimulator, smsSimulator, customerService, shopStatus, callLog, productQueryStats);
    }

    // Log nằm trong, thử lại nằm ngoài: mỗi lần thử một dòng log. Đổi thứ tự thì chỉ còn một dòng cho kết quả cuối
    private static PaymentGateway withLogAndRetry(PaymentGateway gateway, CallLog callLog) {
        return new RetryingPaymentGateway(new LoggingPaymentGateway(gateway, callLog));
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