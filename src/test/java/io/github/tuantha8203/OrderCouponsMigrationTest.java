package io.github.tuantha8203;

import io.github.tuantha8203.config.AppConfig;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Migration V6 phải giữ lại lượt dùng mã của các đơn đã có từ trước (CR3)
class OrderCouponsMigrationTest {

    private static final String URL = AppConfig.dbUrl() + "&currentSchema=migration";

    @Test
    @DisplayName("Đơn cũ vẫn được tính lượt dùng mã và vẫn có trong báo cáo")
    void oldOrdersKeepTheirCoupons() throws Exception {
        execute("DROP SCHEMA IF EXISTS migration CASCADE", "CREATE SCHEMA migration");
        Flyway.configure().dataSource(URL, null, null).target("5").load().migrate();
        execute("INSERT INTO products VALUES ('SKU1', 'Ao', 150000, 10)",
                "INSERT INTO coupons VALUES ('SALE10', 'PERCENT', 10, 0, '2099-12-31', 0, 100)",
                "INSERT INTO orders (customer, status, coupon_code, subtotal, discount, shipping, total, created_on) "
                        + "VALUES ('alice', 'PAID', 'SALE10', 150000, 15000, 30000, 165000, '2026-01-01'), "
                        + "('bob', 'PAID', NULL, 150000, 0, 30000, 180000, '2026-01-01')");

        Main app = new Main(URL);

        assertEquals("SALE10 uses=1 discount=15000", app.handle("report discounts"));
        app.handle("cart add alice SKU1 1");
        assertEquals("ERROR COUPON_ALREADY_USED", app.handle("cart show alice SALE10"));
    }

    @Test
    @DisplayName("Còn mã chưa được chép sang order_coupons thì V11 dừng lại, cột cũ vẫn còn nguyên")
    void refusesToDropCouponCodesThatWereNotCopied() throws Exception {
        execute("DROP SCHEMA IF EXISTS migration CASCADE", "CREATE SCHEMA migration");
        Flyway.configure().dataSource(URL, null, null).target("10").load().migrate();
        execute("INSERT INTO coupons VALUES ('SALE10', 'PERCENT', 10, 0, '2099-12-31', 0, 100)",
                "INSERT INTO orders (customer, status, coupon_code, subtotal, discount, shipping, total, created_on) "
                        + "VALUES ('alice', 'PAID', 'SALE10', 150000, 15000, 30000, 165000, '2026-01-01')");

        assertThrows(FlywayException.class, () -> new Main(URL));

        // Câu lệnh này lỗi nếu cột đã bị xóa
        execute("SELECT coupon_code FROM orders");
    }

    private static void execute(String... statements) throws Exception {
        try (Connection connection = DriverManager.getConnection(URL); Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }
}
