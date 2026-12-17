package io.github.tuantha8203;

import com.sun.net.httpserver.HttpServer;
import io.github.tuantha8203.config.AppConfig;
import io.github.tuantha8203.controller.ApiServer;
import io.github.tuantha8203.controller.ShopController;
import io.github.tuantha8203.external.quickpay.QuickPayClient;
import io.github.tuantha8203.repository.*;
import io.github.tuantha8203.service.*;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;

public class Main {

    private final ShopController controller;
    // CR12: API gọi thẳng service
    private final ApiServer apiServer;
    // CR12: khoá chung cho dòng lệnh và API: mỗi lúc chỉ một lệnh chạy
    private final Object lock = new Object();
    private HttpServer httpServer;

    public Main(String dbUrl) {
        Database database = new Database(dbUrl);
        database.migrate();

        ProductRepository productRepository = new ProductRepository(database);
        CartRepository cartRepository = new CartRepository(database);
        CouponRepository couponRepository = new CouponRepository(database);
        OrderRepository orderRepository = new OrderRepository(database);
        CustomerRepository customerRepository = new CustomerRepository(database);

        CallLog callLog = new CallLog();
        PaymentService paymentService = new PaymentService(new QuickPayClient("shop"), callLog);
        EmailService emailService = new EmailService(callLog);
        ProductService productService = new ProductService(productRepository);
        CartService cartService = new CartService(cartRepository, productRepository, couponRepository, orderRepository);
        CouponService couponService = new CouponService(couponRepository);
        SmsService smsService = new SmsService(callLog);
        CustomerService customerService = new CustomerService(customerRepository);
        OrderService orderService = new OrderService(orderRepository, cartRepository, productRepository, couponRepository, paymentService, emailService, smsService, customerRepository);
        ReportService reportService = new ReportService(orderRepository);
        PriceService priceService = new PriceService(productRepository);

        this.controller = new ShopController(productService, cartService, couponService, orderService, reportService, paymentService, smsService, customerService, callLog, priceService);
        this.apiServer = new ApiServer(productService, cartService, orderService, lock);
    }

    static void main() {
        Main app = new Main(AppConfig.dbUrl());
        int port = app.startApi(8080);
        IO.println("code-design-lab. API: http://127.0.0.1:" + port + ". Gõ lệnh, 'exit' để thoát.");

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
        app.stopApi();
    }

    public String handle(String command) {
        // CR12: khoá chung với API
        synchronized (lock) {
            return controller.handle(command);
        }
    }

    // CR12: mở API; port = 0 thì hệ điều hành tự chọn cổng trống. Trả về cổng thật.
    public int startApi(int port) {
        try {
            // chỉ nghe trên máy này (127.0.0.1), không mở ra mạng ngoài
            httpServer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        httpServer.createContext("/", apiServer);
        httpServer.start();
        return httpServer.getAddress().getPort();
    }

    // CR12
    public void stopApi() {
        if (httpServer != null) {
            httpServer.stop(0);
            httpServer = null;
        }
    }
}