package io.github.tuantha8203;

import com.sun.net.httpserver.HttpServer;
import io.github.tuantha8203.config.AppConfig;
import io.github.tuantha8203.controller.*;
import io.github.tuantha8203.external.quickpay.QuickPayClient;
import io.github.tuantha8203.infra.*;
import io.github.tuantha8203.repository.*;
import io.github.tuantha8203.service.*;
import io.github.tuantha8203.service.checkout.*;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {

    private static final int API_PORT = 8080;

    private final ShopController controller;
    private final ApiController apiController;
    // Dòng lệnh và API chạy ở hai luồng, mà cache, log, các bộ giả lập và việc kiểm tra kho rồi mới trừ đều không chịu được
    // hai lệnh cùng lúc. Nên mỗi lúc chỉ một lệnh chạy
    private final Object lock = new Object();
    private HttpServer apiServer;
    private ExecutorService apiThreads;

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
        UndoHistory undoHistory = new UndoHistory();
        PriceService priceService = new PriceService(productRepository, undoHistory);
        ProductService productService = new ProductService(productRepository);
        PricingService pricingService = new PricingService(couponRepository, orderRepository, clock);
        FlashSaleRepository flashSaleRepository = new JdbcFlashSaleRepository(database);
        FlashSaleService flashSaleService = new FlashSaleService(flashSaleRepository, productRepository);
        CartLines cartLines = new CartLines(productRepository, flashSaleRepository, clock);
        CartService cartService = new CartService(cartRepository, productRepository, cartLines, pricingService);
        CouponService couponService = new CouponService(couponRepository);
        // Thứ tự trong danh sách là thứ tự báo lỗi cho khách
        CheckoutRules checkoutRules = new CheckoutRules(
                List.of(new ShopOpenRule(shopStatus),
                        new CartNotEmptyRule(),
                        new CustomerNotBlockedRule(customerRepository),
                        new QuantityLimitRule(productRepository),
                        new InStockRule(productRepository)),
                List.of(new FirstOrderLimitRule(orderRepository::countByCustomer)));
        OrderService orderService = new OrderService(orderRepository, cartRepository, productRepository, cartLines, checkoutRules, pricingService, paymentService, orderEvents, clock);
        ReportService reportService = new ReportService(orderRepository);
        ExportService exportService = new ExportService(orderRepository, Map.of("csv", new CsvExporter(), "json", new JsonExporter()));

        CommandGroup customerCommands = new CustomerCommands(customerService);
        CommandGroup orderCommands = new OrderCommands(orderService);
        CommandGroup operationsCommands = new OperationsCommands(smsSimulator, callLog, productQueryStats, shopStatus);
        // Khóa là từ đầu tiên của lệnh
        this.controller = new ShopController(Map.ofEntries(
                Map.entry("product", new ProductCommands(productService)),
                Map.entry("price", new PriceCommands(priceService, undoHistory)),
                Map.entry("flash", new FlashCommands(flashSaleService)),
                Map.entry("cart", new CartCommands(cartService)),
                Map.entry("coupon", new CouponCommands(couponService)),
                Map.entry("checkout", orderCommands),
                Map.entry("order", orderCommands),
                Map.entry("customer", customerCommands),
                Map.entry("points", customerCommands),
                Map.entry("report", new ReportCommands(reportService, exportService)),
                Map.entry("payment", new PaymentCommands(paymentService, paymentSimulator)),
                Map.entry("sms", operationsCommands),
                Map.entry("log", operationsCommands),
                Map.entry("stats", operationsCommands),
                Map.entry("shop", operationsCommands)));
        this.apiController = new ApiController(productService, cartService, orderService, lock);
    }

    // Log nằm trong, thử lại nằm ngoài: mỗi lần thử một dòng log. Đổi thứ tự thì chỉ còn một dòng cho kết quả cuối
    private static PaymentGateway withLogAndRetry(PaymentGateway gateway, CallLog callLog) {
        return new RetryingPaymentGateway(new LoggingPaymentGateway(gateway, callLog));
    }

    static void main() {
        Main app = new Main(AppConfig.dbUrl());
        try {
            IO.println("API: http://127.0.0.1:" + app.startApi(API_PORT));
        } catch (UncheckedIOException e) {
            // Thường là cổng đang bận. Dòng lệnh vẫn phải dùng được
            IO.println("Không mở được API ở cổng " + API_PORT + ": " + e.getCause().getMessage());
        }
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
        app.stopApi();
    }

    public String handle(String command) {
        synchronized (lock) {
            return controller.handle(command);
        }
    }

    // Chỉ nghe trên máy này. port = 0 thì hệ điều hành chọn cổng trống. Trả về cổng thật
    public int startApi(int port) {
        try {
            apiServer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // Mặc định HttpServer chỉ có một luồng, một client chậm sẽ chặn mọi client khác
        apiThreads = Executors.newVirtualThreadPerTaskExecutor();
        apiServer.setExecutor(apiThreads);
        apiServer.createContext("/", apiController);
        apiServer.start();
        return apiServer.getAddress().getPort();
    }

    public void stopApi() {
        if (apiServer != null) {
            apiServer.stop(0);
            apiThreads.shutdownNow();
            apiServer = null;
        }
    }
}