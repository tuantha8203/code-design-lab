package io.github.tuantha8203;

import io.github.tuantha8203.config.AppConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/*
 * CR12: test đầu-cuối cho REST API. Danh sách endpoint, lỗi và status nằm ở docs/cr/12-CR12-rest-api.md. Gọi API bằng HttpClient,
 * có lúc kiểm tra chéo bằng lệnh dòng lệnh (cli) để chắc hai giao diện dùng chung dữ liệu.
 */
class ApiE2ETest {

    private static final String DB_URL = AppConfig.dbUrl();
    private static final String TEST_DB_URL = DB_URL + "&currentSchema=api";
    private static final String FUTURE = "2099-12-31";

    private final HttpClient http = HttpClient.newHttpClient();
    private Main app;
    private String baseUrl;

    @BeforeEach
    void setUp() throws Exception {
        // mỗi test một schema sạch; khác schema của MainE2ETest
        try (Connection connection = DriverManager.getConnection(DB_URL); Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS api CASCADE");
            statement.execute("CREATE SCHEMA api");
        }
        app = new Main(TEST_DB_URL);
        int port = app.startApi(0);              // 0 = hệ điều hành tự chọn cổng trống
        baseUrl = "http://127.0.0.1:" + port;
        cli("payment set ok");
        cli("product add SKU1 Ao-thun 150000 10");
        cli("product add SKU2 Quan-jean 400000 5");
    }

    @AfterEach
    void tearDown() {
        app.stopApi();
    }

    private String cli(String command) {
        return app.handle(command);
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path));
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body)).header("Content-Type", "application/json");
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    // trả về "<status> <body>" để so sánh một lần
    private String call(String method, String path, String body) throws Exception {
        HttpResponse<String> response = send(method, path, body);
        return response.statusCode() + " " + response.body();
    }

    // ===== SẢN PHẨM =====

    @Test
    void getProduct() throws Exception {
        assertEquals("200 {\"sku\":\"SKU1\",\"name\":\"Ao-thun\",\"price\":150000,\"stock\":10}", call("GET", "/products/SKU1", null));
    }

    @Test
    void responseIsJson() throws Exception {
        HttpResponse<String> response = send("GET", "/products/SKU1", null);
        assertEquals("application/json; charset=utf-8", response.headers().firstValue("Content-Type").orElse(""));
    }

    @Test
    void getProductNotFound() throws Exception {
        assertEquals("404 {\"error\":\"PRODUCT_NOT_FOUND\"}", call("GET", "/products/NOPE", null));
    }

    // ===== GIỎ HÀNG =====

    @Test
    void addToCart() throws Exception {
        assertEquals("200 {\"customer\":\"alice\",\"sku\":\"SKU1\",\"quantity\":2}", call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":2}"));
        // dòng lệnh thấy hàng vừa thêm qua API
        assertEquals("subtotal=300000\ndiscount=0\nshipping=30000\ntotal=330000", cli("cart show alice"));
    }

    @Test
    void addToCartOutOfStock() throws Exception {
        assertEquals("422 {\"error\":\"OUT_OF_STOCK\"}", call("POST", "/carts/alice/items", "{\"sku\":\"SKU2\",\"quantity\":6}"));
    }

    @Test
    void addToCartBadBody() throws Exception {
        assertEquals("400 {\"error\":\"BAD_REQUEST\"}", call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\"}"));
    }

    @Test
    void getCartWithCoupons() throws Exception {
        cli("coupon add SALE10 PERCENT 10 50000 " + FUTURE + " 0 100");
        cli("coupon add SHIP FREESHIP 0 0 " + FUTURE + " 0 100");
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":2}");
        assertEquals("200 {\"subtotal\":300000,\"discount\":30000,\"shipping\":0,\"total\":270000}", call("GET", "/carts/alice?coupons=SALE10,SHIP", null));
    }

    @Test
    void getCartEmpty() throws Exception {
        assertEquals("422 {\"error\":\"CART_EMPTY\"}", call("GET", "/carts/alice", null));
    }

    // ===== CHECKOUT =====

    @Test
    void checkout() throws Exception {
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":2}");
        assertEquals("201 {\"orderId\":1,\"total\":330000}", call("POST", "/carts/alice/checkout", "{}"));
    }

    @Test
    void checkoutWithCoupons() throws Exception {
        cli("coupon add SALE10 PERCENT 10 50000 " + FUTURE + " 0 100");
        cli("coupon add SHIP FREESHIP 0 0 " + FUTURE + " 0 100");
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":2}");
        assertEquals("201 {\"orderId\":1,\"total\":270000}", call("POST", "/carts/alice/checkout", "{\"coupons\":[\"SALE10\",\"SHIP\"]}"));
    }

    @Test
    void checkoutPaymentFailed() throws Exception {
        cli("payment set fail");
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":1}");
        assertEquals("402 {\"error\":\"PAYMENT_FAILED\"}", call("POST", "/carts/alice/checkout", "{}"));
    }

    @Test
    void checkoutBlocked() throws Exception {
        cli("customer block alice");
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":1}");
        assertEquals("403 {\"error\":\"CUSTOMER_BLOCKED\"}", call("POST", "/carts/alice/checkout", "{}"));
    }

    @Test
    void checkoutMaintenance() throws Exception {
        cli("shop maintenance on");
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":1}");
        assertEquals("503 {\"error\":\"SHOP_CLOSED\"}", call("POST", "/carts/alice/checkout", "{}"));
    }

    // ===== ĐƠN HÀNG =====

    @Test
    void getOrder() throws Exception {
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":2}");
        call("POST", "/carts/alice/checkout", "{}");
        assertEquals("200 {\"id\":1,\"customer\":\"alice\",\"status\":\"PAID\",\"total\":330000}", call("GET", "/orders/1", null));
    }

    @Test
    void getOrderNotFound() throws Exception {
        assertEquals("404 {\"error\":\"ORDER_NOT_FOUND\"}", call("GET", "/orders/99", null));
    }

    @Test
    void getOrderBadId() throws Exception {
        assertEquals("400 {\"error\":\"BAD_REQUEST\"}", call("GET", "/orders/abc", null));
    }

    // ===== ĐỊNH TUYẾN =====

    @Test
    void unknownPath() throws Exception {
        assertEquals("404 {\"error\":\"NOT_FOUND\"}", call("GET", "/hello", null));
    }

    @Test
    void wrongMethod() throws Exception {
        assertEquals("405 {\"error\":\"METHOD_NOT_ALLOWED\"}", call("DELETE", "/products/SKU1", null));
    }

    // ===== HAI GIAO DIỆN =====

    @Test
    void customerNameWithSpace() throws Exception {
        assertEquals("200 {\"customer\":\"Nguyen Van A\",\"sku\":\"SKU1\",\"quantity\":1}", call("POST", "/carts/Nguyen%20Van%20A/items", "{\"sku\":\"SKU1\",\"quantity\":1}"));
        assertEquals("201 {\"orderId\":1,\"total\":180000}", call("POST", "/carts/Nguyen%20Van%20A/checkout", "{}"));
        assertEquals("200 {\"id\":1,\"customer\":\"Nguyen Van A\",\"status\":\"PAID\",\"total\":180000}", call("GET", "/orders/1", null));
    }

    @Test
    void cliSeesApiChanges() throws Exception {
        call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":2}");
        call("POST", "/carts/alice/checkout", "{}");
        assertEquals("order 1 alice PAID total=330000", cli("order show 1"));
    }

    @Test
    void apiSeesCliChanges() throws Exception {
        cli("cart add bob SKU2 1");
        assertEquals("200 {\"subtotal\":400000,\"discount\":0,\"shipping\":30000,\"total\":430000}", call("GET", "/carts/bob", null));
    }

    // ===== ĐẦU VÀO SAI =====

    @Test
    void zeroQuantity() throws Exception {
        assertEquals("422 {\"error\":\"INVALID_QUANTITY\"}", call("POST", "/carts/alice/items", "{\"sku\":\"SKU1\",\"quantity\":0}"));
    }

    @Test
    void unreadableBodies() throws Exception {
        cli("cart add alice SKU1 1");
        for (String body : List.of("", "xin chào", "{", "{\"coupons\":[\"\"]}", "{\"coupons\":[1]}", "{\"coupons\":\"SALE10\"}", "{} thừa")) {
            assertEquals("400 {\"error\":\"BAD_REQUEST\"}", call("POST", "/carts/alice/checkout", body), body);
        }
        assertEquals("ERROR ORDER_NOT_FOUND", cli("order show 1"));
    }

    @Test
    void systemErrorHidesDetails() throws Exception {
        try (Connection connection = DriverManager.getConnection(TEST_DB_URL); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE orders CASCADE");
        }
        assertEquals("500 {\"error\":\"INTERNAL_ERROR\"}", call("GET", "/orders/1", null));
    }

    // ===== CHẠY CÙNG LÚC =====

    @Test
    void slowClientBlocksNobody() throws Exception {
        try (Socket slow = new Socket("127.0.0.1", URI.create(baseUrl).getPort())) {
            // hứa gửi 100 byte rồi im lặng
            slow.getOutputStream().write("POST /carts/alice/checkout HTTP/1.1\r\nHost: x\r\nContent-Length: 100\r\n\r\n{".getBytes(StandardCharsets.UTF_8));
            slow.getOutputStream().flush();
            Thread.sleep(200);

            assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
                assertEquals("SKU1 Ao-thun 150000 10", cli("product show SKU1"));
                assertEquals("404 {\"error\":\"PRODUCT_NOT_FOUND\"}", call("GET", "/products/NOPE", null));
            });
        }
    }

    @Test
    void onlyOneCustomerGetsTheLastItem() throws Exception {
        cli("product add LAST Ao-cuoi 100000 1");
        List<Future<String>> results = new ArrayList<>();
        try (ExecutorService customers = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 8; i++) {
                cli("cart add khach" + i + " LAST 1");
            }
            for (int i = 0; i < 8; i++) {
                String path = "/carts/khach" + i + "/checkout";
                results.add(customers.submit(() -> call("POST", path, "{}")));
            }
        }
        int sold = 0;
        for (Future<String> result : results) {
            if (result.get().startsWith("201 ")) {
                sold++;
            } else {
                assertEquals("422 {\"error\":\"OUT_OF_STOCK\"}", result.get());
            }
        }
        assertEquals(1, sold);
        assertEquals("LAST Ao-cuoi 100000 0", cli("product show LAST"));
    }

    // ===== FLASH SALE (CR14) =====

    @Test
    void flashPriceInApi() throws Exception {
        cli("flash add 30 2000-01-01T00:00 2099-12-31T00:00 SKU1");
        cli("cart add alice SKU1 2");
        assertEquals("200 {\"subtotal\":210000,\"discount\":0,\"shipping\":30000,\"total\":240000}", call("GET", "/carts/alice", null));
        assertEquals("200 {\"sku\":\"SKU1\",\"name\":\"Ao-thun\",\"price\":150000,\"stock\":10}", call("GET", "/products/SKU1", null));
        assertEquals("201 {\"orderId\":1,\"total\":240000}", call("POST", "/carts/alice/checkout", "{}"));
    }
}
