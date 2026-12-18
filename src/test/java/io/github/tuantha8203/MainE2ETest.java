package io.github.tuantha8203;

import io.github.tuantha8203.config.AppConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 * Test đầu-cuối cho giai đoạn 1. Test chỉ gọi ShopApp.handle(lệnh) và so chuỗi trả về,
 * không biết gì về class bên trong, nên vẫn dùng được suốt giai đoạn 2.
 *
 * LỆNH                                                               KẾT QUẢ KHI THÀNH CÔNG
 * product add <sku> <tên> <giá> <tồn kho>                            OK product <sku>
 * product limit <sku> <n>                                            OK product <sku> limit <n>   (0 = không giới hạn)
 * product show <sku>                                                 <sku> <tên> <giá> <tồn kho>
 * coupon add <mã> <PERCENT|FIXED|FREESHIP|BUY2GET1> <giá trị> <giảm tối đa> <hạn dùng> <đơn tối thiểu> <số lượt>
 *                                                                    OK coupon <mã>
 * cart add <khách> <sku> <số lượng>                                  OK cart <khách> <sku> <số lượng>
 * cart remove <khách> <sku>                                          OK cart <khách> <sku> removed
 * cart shipping <khách> <STANDARD|EXPRESS|PICKUP>                     OK shipping <khách> <cách giao>
 * cart show <khách> [mã1] [mã2]                                      subtotal=..\ndiscount=..\nshipping=..\ntotal=..
 * checkout <khách> [mã1] [mã2]                                       OK order <id> total=<tổng>
 * order show <id>                                                    order <id> <khách> <trạng thái> total=<tổng>
 * order ship <id> / order complete <id>                              OK order <id> SHIPPING / COMPLETED
 * order cancel <id>                                                  OK order <id> CANCELLED
 * shop maintenance on / off                                          OK maintenance on / off
 * customer block <khách> / customer unblock <khách>                  OK customer <khách> blocked / unblocked
 * price set <sku> <giá>                                              OK price <sku> <giá>   (giá phải > 0, không thì INVALID_PRICE)
 * price discount <%> <sku...|all>                                    OK price discount <%>% <n> products   (% từ 1 tới 90, không thì INVALID_PERCENT)
 * price undo | price redo                                            OK undo|redo <set <sku> <giá>|discount <%>% <n> products>, hoặc NOTHING_TO_UNDO|REDO
 * flash add <%> <từ> <đến> <sku...|all>                              OK flash <%>% <n> products <từ> <đến>   (giờ dạng 2026-12-20T20:00, không tính lúc <đến>;
 *                                                                    luật ở docs/cr/14-CR14-flash-sale.md; <đến> không sau <từ> thì INVALID_TIME_RANGE)
 * report revenue <yyyy-MM-dd>                                        revenue <ngày> orders=<số đơn> total=<tổng>
 * report top-products <n>                                            mỗi dòng: <sku> qty=<số lượng>
 * report discounts                                                   mỗi dòng: <mã> uses=<lượt> discount=<tổng giảm>
 * report export csv                                                  nội dung CSV, cột cuối là status, ô có dấu phẩy, nháy kép hoặc xuống dòng thì bọc trong "..."
 * report export json                                                 mảng JSON một dòng, mỗi đơn gồm cả coupons và lines. Cả hai định dạng đều xuất đơn đã hủy
 * payment set <ok|fail|random>                                       OK payment <ok|fail|random>
 * payment set down <n>                                               OK payment down <n>   (n lần gọi cổng kế tiếp lỗi tạm thời, rồi về ok)
 * payment gateway <fakepay|quickpay>                                 OK payment gateway <tên>   (mặc định fakepay)
 * sms set <ok|fail>                                                  OK sms <ok|fail>   (mặc định ok, fail = cổng SMS sập hẳn)
 * sms set down <n>                                                   OK sms down <n>   (n lần gửi kế tiếp lỗi tạm thời, rồi về ok)
 * points show <khách>                                                points <khách> <điểm>   (chưa mua lần nào thì 0)
 * log show                                                           mỗi dòng một lần gọi ra ngoài, chưa có thì rỗng
 * stats product-queries                                              product-queries <số lần đọc bảng products>
 * stats reset                                                        OK stats reset
 *
 * QUY TẮC
 * - Tiền là số nguyên VND. Tên sản phẩm là một từ, không có dấu cách.
 * - Kết quả nhiều dòng nối bằng "\n", không có "\n" ở cuối.
 * - Phí ship: STANDARD 30000, EXPRESS 40000 + 5000 * tổng số lượng, PICKUP 0. Chưa chọn thì là STANDARD,
 *   đặt hàng xong thì về lại STANDARD.
 * - Mã giảm giá chỉ giảm trên tạm tính (subtotal), trừ FREESHIP.
 * - PERCENT: giảm = subtotal * giá trị / 100, làm tròn xuống, không vượt "giảm tối đa" (0 = không giới hạn).
 * - FIXED: giảm = giá trị, nhưng không vượt subtotal. Cột "giảm tối đa" ghi 0.
 * - FREESHIP: discount giữ 0. Phí ship STANDARD về 0, EXPRESS giảm 30000, PICKUP báo COUPON_NOT_APPLICABLE (kiểm tra sau cùng).
 *   Cột "giá trị" và "giảm tối đa" ghi 0.
 * - BUY2GET1: với từng sản phẩm, cứ 3 cái thì 1 cái miễn phí. Cột "giá trị" và "giảm tối đa" ghi 0.
 * - Loại mã khác bốn loại trên: coupon add báo INVALID_COUPON và không lưu.
 * - Mã còn hạn tới hết ngày hạn dùng. Đủ điều kiện khi subtotal >= đơn tối thiểu.
 * - Mỗi đơn tối đa một mã giảm tiền (PERCENT, FIXED, BUY2GET1) và một mã ship (FREESHIP), nhập theo thứ tự nào cũng được.
 *   Khác đi thì báo COUPON_COMBINATION_NOT_ALLOWED, sau khi đã tìm thấy mọi mã.
 * - Mã giảm tiền áp trước. Đơn tối thiểu của mã ship so với tiền hàng đã trừ mã giảm tiền.
 * - Thứ tự kiểm tra từng mã: NOT_FOUND -> EXPIRED -> MIN_ORDER_NOT_MET -> ALREADY_USED -> USAGE_LIMIT_REACHED.
 * - Thứ tự kiểm tra khi checkout: SHOP_CLOSED -> CART_EMPTY -> CUSTOMER_BLOCKED -> QUANTITY_LIMIT_EXCEEDED -> OUT_OF_STOCK
 *   -> luật mã giảm giá -> FIRST_ORDER_LIMIT -> PAYMENT_FAILED. cart show chỉ xem giá, không chạy các luật đặt hàng.
 * - FIRST_ORDER_LIMIT: khách chưa có đơn nào (không tính đơn đã hủy) thì tổng tiền không được vượt 3000000.
 * - Thanh toán thành công: đơn ở trạng thái PAID, trừ tồn kho, xóa giỏ, ghi một lượt dùng mã.
 * - Đơn có tổng tiền 0 thì không gọi cổng thanh toán, coi như thành công.
 * - Đổi cổng không làm mất chế độ ok / fail / random / down đang đặt.
 * - Cổng lỗi tạm thời thì thử lại ngay, tối đa 3 lần tính cả lần đầu. Vẫn lỗi thì báo PAYMENT_FAILED. Bị từ chối thì không thử lại.
 * - Dòng log: PAY <cổng> amount=<tiền> attempt=<lần thử> <OK|DECLINED|DOWN>, REFUND giống PAY,
 *   <EMAIL|SMS> <confirm|cancel> <khách> order=<id> attempt=<lần thử> <OK|DOWN>.
 * - Đặt hàng xong: cộng total / 10000 điểm (làm tròn xuống), rồi gửi email, rồi SMS. Hủy đơn thì trừ lại đúng số điểm đó và
 *   cũng báo qua hai kênh. Các việc này bị lỗi thì chỉ ghi log, đơn vẫn thành công. SMS thử lại tối đa 3 lần.
 * - Mỗi sản phẩm chỉ đọc từ database một lần cho tới khi nó thay đổi. Sản phẩm không tồn tại thì lần nào cũng đọc lại.
 * - Thanh toán thất bại: không tạo đơn, không đổi gì cả.
 * - Trạng thái đơn: PAID -> SHIPPING -> COMPLETED, PAID -> CANCELLED. Chuyển khác đi thì báo INVALID_STATUS, đơn giữ nguyên.
 * - Hủy đơn: hoàn tiền qua cổng đã thu (đơn 0đ thì không gọi cổng), cộng lại kho, trả lại lượt dùng mã. Không khôi phục giỏ.
 *   Thứ tự kiểm tra: ORDER_NOT_FOUND -> INVALID_STATUS -> REFUND_NOT_SUPPORTED (quickpay) -> REFUND_FAILED. Lỗi thì không đổi gì.
 * - Báo cáo doanh thu, top sản phẩm, giảm giá không tính đơn đã hủy. CSV vẫn có.
 * - Database mới thì id đơn hàng bắt đầu từ 1.
 *
 * MÃ LỖI (in ra "ERROR <mã>")
 * PRODUCT_NOT_FOUND, OUT_OF_STOCK, CART_EMPTY, COUPON_NOT_FOUND, COUPON_EXPIRED,
 * COUPON_MIN_ORDER_NOT_MET, COUPON_ALREADY_USED, COUPON_USAGE_LIMIT_REACHED, COUPON_COMBINATION_NOT_ALLOWED,
 * COUPON_NOT_APPLICABLE, SHIPPING_METHOD_NOT_FOUND,
 * SHOP_CLOSED, CUSTOMER_BLOCKED, QUANTITY_LIMIT_EXCEEDED, FIRST_ORDER_LIMIT,
 * PAYMENT_FAILED, PAYMENT_GATEWAY_NOT_FOUND, ORDER_NOT_FOUND, INVALID_STATUS, REFUND_NOT_SUPPORTED,
 * REFUND_FAILED, INVALID_PRICE, INVALID_QUANTITY, INVALID_COUPON, UNKNOWN_COMMAND,
 * INTERNAL_ERROR (mọi lỗi ngoài dự kiến: database lỗi, tràn số tiền, lệnh thiếu hoặc sai tham số; chi tiết chỉ ghi ra log)
 */
class MainE2ETest {

    private static final String FUTURE = "2099-12-31";
    private static final String PAST = "2000-01-01";
    private static final String TODAY = LocalDate.now().toString();

    private static final String DB_URL = AppConfig.dbUrl();
    private static final String TEST_DB_URL = DB_URL + "&currentSchema=test";

    private Main app;

    @BeforeEach
    void setUp() throws Exception {
        try (Connection connection = DriverManager.getConnection(DB_URL); Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS test CASCADE");
            statement.execute("CREATE SCHEMA test");
        }
        app = new Main(TEST_DB_URL);
        run("payment set ok");
        run("product add SKU1 Ao-thun 150000 10");
        run("product add SKU2 Quan-jean 400000 5");
    }

    private String run(String command) {
        return app.handle(command);
    }

    private void addSale10() {
        run("coupon add SALE10 PERCENT 10 50000 " + FUTURE + " 0 100");
    }

    private static String breakdown(long subtotal, long discount, long shipping, long total) {
        return "subtotal=" + subtotal + "\n" + "discount=" + discount + "\n" + "shipping=" + shipping + "\n" + "total=" + total;
    }

    @Nested
    @DisplayName("Sản phẩm và giỏ hàng")
    class ProductsAndCart {

        @Test
        @DisplayName("Thêm sản phẩm rồi xem lại")
        void addAndShowProduct() {
            assertEquals("OK product SKU3", run("product add SKU3 Mu 50000 20"));
            assertEquals("SKU3 Mu 50000 20", run("product show SKU3"));
        }

        @Test
        @DisplayName("Xem sản phẩm không tồn tại")
        void showUnknownProduct() {
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("product show NOPE"));
        }

        @Test
        @DisplayName("Thêm sản phẩm giá âm thì báo lỗi và không lưu")
        void addProductWithNegativePrice() {
            assertEquals("ERROR INVALID_PRICE", run("product add SKU9 Ao -5000 10"));
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("product show SKU9"));
        }

        @Test
        @DisplayName("Thêm vào giỏ sản phẩm không tồn tại")
        void cartAddUnknownProduct() {
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("cart add alice NOPE 1"));
        }

        @Test
        @DisplayName("Thêm vào giỏ nhiều hơn tồn kho")
        void cartAddMoreThanStock() {
            assertEquals("ERROR OUT_OF_STOCK", run("cart add alice SKU2 6"));
        }

        @Test
        @DisplayName("Thêm vào giỏ số lượng 0 hoặc âm thì báo lỗi và giỏ không đổi")
        void cartAddNonPositiveQuantity() {
            assertEquals("ERROR INVALID_QUANTITY", run("cart add alice SKU1 -5"));
            assertEquals("ERROR INVALID_QUANTITY", run("cart add alice SKU1 0"));
            assertEquals("ERROR CART_EMPTY", run("cart show alice"));
        }

        @Test
        @DisplayName("Xem giỏ không dùng mã")
        void cartShowWithoutCoupon() {
            assertEquals("OK cart alice SKU1 2", run("cart add alice SKU1 2"));
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));
        }

        @Test
        @DisplayName("Thêm cùng sản phẩm hai lần thì cộng dồn số lượng")
        void cartAddSameProductTwiceAddsUp() {
            run("cart add alice SKU1 1");
            run("cart add alice SKU1 1");
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));
        }

        @Test
        @DisplayName("Bỏ sản phẩm khỏi giỏ")
        void cartRemove() {
            run("cart add alice SKU1 2");
            assertEquals("OK cart alice SKU1 removed", run("cart remove alice SKU1"));
            assertEquals("ERROR CART_EMPTY", run("cart show alice"));
        }
    }

    @Nested
    @DisplayName("Mã giảm giá (xem trước trong giỏ)")
    class Coupons {

        @Test
        @DisplayName("Mã phần trăm")
        void percentCoupon() {
            assertEquals("OK coupon SALE10", run("coupon add SALE10 PERCENT 10 50000 " + FUTURE + " 0 100"));
            run("cart add alice SKU1 2");
            assertEquals(breakdown(300000, 30000, 30000, 300000), run("cart show alice SALE10"));
        }

        @Test
        @DisplayName("Mã phần trăm bị chặn bởi mức giảm tối đa")
        void percentCouponCapped() {
            run("coupon add BIG20 PERCENT 20 50000 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            assertEquals(breakdown(300000, 50000, 30000, 280000), run("cart show alice BIG20"));
        }

        @Test
        @DisplayName("Mã giảm số tiền cố định")
        void fixedCoupon() {
            run("coupon add GIAM50K FIXED 50000 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            assertEquals(breakdown(300000, 50000, 30000, 280000), run("cart show alice GIAM50K"));
        }

        @Test
        @DisplayName("Mã cố định lớn hơn tạm tính thì chỉ giảm bằng tạm tính")
        void fixedCouponLargerThanSubtotal() {
            run("coupon add GIAM500K FIXED 500000 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 1");
            assertEquals(breakdown(150000, 150000, 30000, 30000), run("cart show alice GIAM500K"));
        }

        @Test
        @DisplayName("Tạo mã với loại không tồn tại thì báo lỗi và không lưu")
        void unknownCouponTypeIsRejected() {
            assertEquals("ERROR INVALID_COUPON", run("coupon add TET FRESHIP 0 0 " + FUTURE + " 0 100"));
            run("cart add alice SKU1 1");
            assertEquals("ERROR COUPON_NOT_FOUND", run("cart show alice TET"));
        }

        @Test
        @DisplayName("Loại mã lạ đã nằm sẵn trong database thì lộ ra lỗi, không âm thầm giảm 0 đồng")
        void unknownTypeInDatabaseIsNotSilent() throws Exception {
            try (Connection connection = DriverManager.getConnection(TEST_DB_URL); Statement statement = connection.createStatement()) {
                statement.execute("INSERT INTO coupons VALUES ('OLD', 'FRESHIP', 0, 0, '" + FUTURE + "', 0, 100)");
            }
            run("cart add alice SKU1 1");
            assertEquals("ERROR INTERNAL_ERROR", run("cart show alice OLD"));
        }

        @Test
        @DisplayName("Tạo mã có số âm hoặc giảm quá 100% thì báo lỗi và không lưu")
        void invalidCouponIsRejected() {
            assertEquals("ERROR INVALID_COUPON", run("coupon add BAD FIXED -5000 0 " + FUTURE + " 0 100"));
            assertEquals("ERROR INVALID_COUPON", run("coupon add BAD PERCENT 101 0 " + FUTURE + " 0 100"));
            assertEquals("ERROR INVALID_COUPON", run("coupon add BAD PERCENT 10 -1 " + FUTURE + " 0 100"));
            assertEquals("ERROR INVALID_COUPON", run("coupon add BAD PERCENT 10 0 " + FUTURE + " -1 100"));
            assertEquals("ERROR INVALID_COUPON", run("coupon add BAD PERCENT 10 0 " + FUTURE + " 0 -1"));
            run("cart add alice SKU1 1");
            assertEquals("ERROR COUPON_NOT_FOUND", run("cart show alice BAD"));
        }

        @Test
        @DisplayName("Mã giảm đúng 100% là hợp lệ")
        void fullPercentCouponIsAllowed() {
            assertEquals("OK coupon FREE", run("coupon add FREE PERCENT 100 0 " + FUTURE + " 0 100"));
            run("cart add alice SKU1 1");
            assertEquals(breakdown(150000, 150000, 30000, 30000), run("cart show alice FREE"));
        }

        @Test
        @DisplayName("Mã không tồn tại")
        void unknownCoupon() {
            run("cart add alice SKU1 2");
            assertEquals("ERROR COUPON_NOT_FOUND", run("cart show alice NOPE"));
        }

        @Test
        @DisplayName("Mã hết hạn")
        void expiredCoupon() {
            run("coupon add OLD10 PERCENT 10 0 " + PAST + " 0 100");
            run("cart add alice SKU1 2");
            assertEquals("ERROR COUPON_EXPIRED", run("cart show alice OLD10"));
        }

        @Test
        @DisplayName("Mã hết hạn hôm nay vẫn dùng được")
        void couponExpiringTodayIsValid() {
            run("coupon add TODAY10 PERCENT 10 0 " + TODAY + " 0 100");
            run("cart add alice SKU1 2");
            assertEquals(breakdown(300000, 30000, 30000, 300000), run("cart show alice TODAY10"));
        }

        @Test
        @DisplayName("Đơn chưa đủ giá trị tối thiểu")
        void minOrderNotMet() {
            run("coupon add VIP PERCENT 10 0 " + FUTURE + " 500000 100");
            run("cart add alice SKU1 2");
            assertEquals("ERROR COUPON_MIN_ORDER_NOT_MET", run("cart show alice VIP"));
        }

        @Test
        @DisplayName("Đơn vừa đúng giá trị tối thiểu thì được dùng mã")
        void minOrderExactlyMet() {
            run("coupon add VIP300 PERCENT 10 0 " + FUTURE + " 300000 100");
            run("cart add alice SKU1 2");
            assertEquals(breakdown(300000, 30000, 30000, 300000), run("cart show alice VIP300"));
        }
    }

    @Nested
    @DisplayName("Checkout")
    class Checkout {

        @Test
        @DisplayName("Checkout thành công với mã")
        void checkoutWithCoupon() {
            addSale10();
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=300000", run("checkout alice SALE10"));
            assertEquals("order 1 alice PAID total=300000", run("order show 1"));
        }

        @Test
        @DisplayName("Checkout thành công không dùng mã")
        void checkoutWithoutCoupon() {
            run("cart add alice SKU1 1");
            assertEquals("OK order 1 total=180000", run("checkout alice"));
        }

        @Test
        @DisplayName("Checkout trừ tồn kho và xóa giỏ")
        void checkoutReducesStockAndClearsCart() {
            run("cart add alice SKU1 2");
            run("checkout alice");
            assertEquals("SKU1 Ao-thun 150000 8", run("product show SKU1"));
            assertEquals("ERROR CART_EMPTY", run("cart show alice"));
        }

        @Test
        @DisplayName("Checkout giỏ rỗng")
        void checkoutEmptyCart() {
            assertEquals("ERROR CART_EMPTY", run("checkout bob"));
        }

        @Test
        @DisplayName("Mỗi khách chỉ dùng một mã một lần")
        void couponOncePerCustomer() {
            addSale10();
            run("cart add alice SKU1 2");
            run("checkout alice SALE10");

            run("cart add alice SKU1 2");
            assertEquals("ERROR COUPON_ALREADY_USED", run("checkout alice SALE10"));

            run("cart add bob SKU1 2");
            assertEquals("OK order 2 total=300000", run("checkout bob SALE10"));
        }

        @Test
        @DisplayName("Mã hết lượt dùng")
        void couponUsageLimitReached() {
            run("coupon add ONCE PERCENT 10 0 " + FUTURE + " 0 1");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=300000", run("checkout alice ONCE"));

            run("cart add bob SKU1 2");
            assertEquals("ERROR COUPON_USAGE_LIMIT_REACHED", run("checkout bob ONCE"));
        }

        @Test
        @DisplayName("Thanh toán thất bại thì không có gì thay đổi")
        void paymentFailedChangesNothing() {
            addSale10();
            run("cart add alice SKU1 2");

            assertEquals("OK payment fail", run("payment set fail"));
            assertEquals("ERROR PAYMENT_FAILED", run("checkout alice SALE10"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));

            run("payment set ok");
            assertEquals("OK order 1 total=300000", run("checkout alice SALE10"));
        }
    }

    @Nested
    @DisplayName("CR2: cart show và checkout cùng luật áp mã")
    class Cr2CartShowMatchesCheckout {

        @Test
        void cartShowCouponAlreadyUsed() {
            addSale10();
            run("cart add alice SKU1 1");
            assertEquals("OK order 1 total=165000", run("checkout alice SALE10"));
            run("cart add alice SKU1 2");
            assertEquals("ERROR COUPON_ALREADY_USED", run("cart show alice SALE10"));
            assertEquals("ERROR COUPON_ALREADY_USED", run("checkout alice SALE10"));
        }

        @Test
        void cartShowCouponUsageLimitReached() {
            run("coupon add ONCE PERCENT 10 0 " + FUTURE + " 0 1");
            run("cart add alice SKU1 1");
            run("checkout alice ONCE");
            run("cart add bob SKU1 1");
            assertEquals("ERROR COUPON_USAGE_LIMIT_REACHED", run("cart show bob ONCE"));
        }

        @Test
        void minOrderCheckedBeforeAlreadyUsed() {
            run("coupon add VIP PERCENT 10 0 " + FUTURE + " 500000 100");
            run("cart add alice SKU2 2");
            assertEquals("OK order 1 total=750000", run("checkout alice VIP"));
            run("cart add alice SKU1 1");
            assertEquals("ERROR COUPON_MIN_ORDER_NOT_MET", run("cart show alice VIP"));
        }

        @Test
        void otherCustomerCanStillUseCoupon() {
            addSale10();
            run("cart add alice SKU1 1");
            run("checkout alice SALE10");
            run("cart add bob SKU1 2");
            assertEquals(breakdown(300000, 30000, 30000, 300000), run("cart show bob SALE10"));
        }
    }

    @Nested
    @DisplayName("Trạng thái đơn hàng")
    class Orders {

        @Test
        @DisplayName("Giao rồi hoàn tất đơn")
        void shipThenComplete() {
            run("cart add alice SKU1 1");
            run("checkout alice");

            assertEquals("OK order 1 SHIPPING", run("order ship 1"));
            assertEquals("order 1 alice SHIPPING total=180000", run("order show 1"));
            assertEquals("OK order 1 COMPLETED", run("order complete 1"));
            assertEquals("order 1 alice COMPLETED total=180000", run("order show 1"));
        }

        @Test
        @DisplayName("Xem đơn không tồn tại")
        void unknownOrder() {
            assertEquals("ERROR ORDER_NOT_FOUND", run("order show 99"));
        }
    }

    @Nested
    @DisplayName("Báo cáo admin")
    class Reports {

        // alice: 2 x SKU1 = 300000, giảm 30000, ship 30000 -> 300000
        // bob: SKU1 + SKU2 = 550000, giảm 10% = 55000 nhưng tối đa 50000, ship 30000 -> 530000
        @BeforeEach
        void twoOrdersToday() {
            addSale10();
            run("cart add alice SKU1 2");
            run("checkout alice SALE10");
            run("cart add bob SKU1 1");
            run("cart add bob SKU2 1");
            run("checkout bob SALE10");
        }

        @Test
        @DisplayName("Doanh thu hôm nay")
        void revenueToday() {
            assertEquals("revenue " + TODAY + " orders=2 total=830000", run("report revenue " + TODAY));
        }

        @Test
        @DisplayName("Doanh thu ngày không có đơn")
        void revenueOtherDay() {
            assertEquals("revenue 2000-01-01 orders=0 total=0", run("report revenue 2000-01-01"));
        }

        @Test
        @DisplayName("Top sản phẩm bán chạy")
        void topProducts() {
            assertEquals("SKU1 qty=3\nSKU2 qty=1", run("report top-products 5"));
            assertEquals("SKU1 qty=3", run("report top-products 1"));
        }

        @Test
        @DisplayName("Tổng tiền giảm theo mã")
        void discountsByCoupon() {
            assertEquals("SALE10 uses=2 discount=80000", run("report discounts"));
        }

        @Test
        @DisplayName("Xuất CSV")
        void exportCsv() {
            String expected = "order_id,date,customer,subtotal,discount,shipping,total,status\n" + "1," + TODAY + ",alice,300000,30000,30000,300000,PAID\n" + "2," + TODAY + ",bob,550000,50000,30000,530000,PAID";
            assertEquals(expected, run("report export csv"));
        }
    }

    @Test
    @DisplayName("Database lỗi thì khách chỉ thấy INTERNAL_ERROR, không thấy chi tiết")
    void databaseErrorIsHidden() throws Exception {
        try (Connection connection = DriverManager.getConnection(TEST_DB_URL); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE orders CASCADE");
        }
        assertEquals("ERROR INTERNAL_ERROR", run("order show 1"));
        assertEquals("ERROR INTERNAL_ERROR", run("report revenue " + TODAY));
    }

    @Test
    @DisplayName("Giỏ hàng tràn số tiền thì báo INTERNAL_ERROR, không làm dừng CLI")
    void moneyOverflowIsHandled() {
        run("payment set ok");
        run("product add BIG1 To 9000000000000000000 10");
        run("product add BIG2 To 5000000000000000000 10");
        run("cart add an BIG1 1");
        run("cart add an BIG2 1");
        assertEquals("ERROR INTERNAL_ERROR", run("cart show an"));
        assertEquals("ERROR INTERNAL_ERROR", run("checkout an"));
    }

    @Test
    @DisplayName("Lệnh thiếu hoặc sai tham số thì báo INTERNAL_ERROR, không làm dừng CLI")
    void malformedArgumentsAreHandled() {
        assertEquals("ERROR INTERNAL_ERROR", run("order show abc"));
        assertEquals("ERROR INTERNAL_ERROR", run("cart add"));
    }

    @Test
    @DisplayName("Lệnh không hợp lệ")
    void unknownCommand() {
        assertEquals("ERROR UNKNOWN_COMMAND", run("hello"));
    }

    @Nested
    @DisplayName("CR1: mã miễn phí ship và mua 2 tặng 1")
    class Cr1NewCouponTypes {

        @Test
        void freeShipCartShow() {
            run("coupon add SHIP0 FREESHIP 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            assertEquals(breakdown(300000, 0, 0, 300000), run("cart show alice SHIP0"));
        }

        @Test
        void freeShipCheckout() {
            run("coupon add SHIP0 FREESHIP 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=300000", run("checkout alice SHIP0"));
            assertEquals("order 1 alice PAID total=300000", run("order show 1"));
        }

        @Test
        void freeShipMinOrderNotMet() {
            run("coupon add SHIP500 FREESHIP 0 0 " + FUTURE + " 500000 100");
            run("cart add alice SKU1 2");
            assertEquals("ERROR COUPON_MIN_ORDER_NOT_MET", run("cart show alice SHIP500"));
        }

        @Test
        void buy2Get1() {
            run("coupon add B2G1 BUY2GET1 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 3");
            assertEquals(breakdown(450000, 150000, 30000, 330000), run("cart show alice B2G1"));
        }

        @Test
        void buy2Get1MultipleGroups() {
            run("coupon add B2G1 BUY2GET1 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 7");
            run("cart add alice SKU2 2");
            // SKU1: 7 cái -> 2 cái miễn phí = 300000; SKU2: 2 cái -> 0
            assertEquals(breakdown(1850000, 300000, 30000, 1580000), run("cart show alice B2G1"));
        }

        @Test
        void buy2Get1NotEnoughOfOneProduct() {
            run("coupon add B2G1 BUY2GET1 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            run("cart add alice SKU2 1");
            assertEquals(breakdown(700000, 0, 30000, 730000), run("cart show alice B2G1"));
        }

        @Test
        void buy2Get1CheckoutAndReport() {
            run("coupon add B2G1 BUY2GET1 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 3");
            assertEquals("OK order 1 total=330000", run("checkout alice B2G1"));
            assertEquals("B2G1 uses=1 discount=150000", run("report discounts"));
        }
    }

    @Nested
    @DisplayName("CR3: áp hai mã cùng lúc")
    class Cr3TwoCoupons {

        @BeforeEach
        void coupons() {
            addSale10();
            run("coupon add GIAM50K FIXED 50000 0 " + FUTURE + " 0 100");
            run("coupon add SHIP0 FREESHIP 0 0 " + FUTURE + " 0 100");
            run("coupon add SHIP300 FREESHIP 0 0 " + FUTURE + " 300000 100");
            run("cart add alice SKU1 2");
        }

        @Test
        void moneyAndShipCoupon() {
            assertEquals(breakdown(300000, 30000, 0, 270000), run("cart show alice SALE10 SHIP0"));
        }

        @Test
        void inputOrderDoesNotMatter() {
            assertEquals(breakdown(300000, 30000, 0, 270000), run("cart show alice SHIP0 SALE10"));
        }

        @Test
        void twoMoneyCouponsNotAllowed() {
            assertEquals("ERROR COUPON_COMBINATION_NOT_ALLOWED", run("cart show alice SALE10 GIAM50K"));
        }

        @Test
        void sameCouponTwiceNotAllowed() {
            assertEquals("ERROR COUPON_COMBINATION_NOT_ALLOWED", run("cart show alice SHIP0 SHIP0"));
        }

        @Test
        void moreThanTwoCouponsNotAllowed() {
            assertEquals("ERROR COUPON_COMBINATION_NOT_ALLOWED", run("cart show alice SALE10 SHIP0 GIAM50K"));
        }

        @Test
        void unknownSecondCoupon() {
            assertEquals("ERROR COUPON_NOT_FOUND", run("cart show alice SALE10 NOPE"));
        }

        @Test
        void shipMinOrderCheckedAfterMoneyDiscount() {
            // sau SALE10 còn 270000 < 300000
            assertEquals("ERROR COUPON_MIN_ORDER_NOT_MET", run("cart show alice SALE10 SHIP300"));
        }

        @Test
        void shipMinOrderAloneIsMet() {
            assertEquals(breakdown(300000, 0, 0, 300000), run("cart show alice SHIP300"));
        }

        @Test
        void checkoutTwoCouponsAndReport() {
            assertEquals("OK order 1 total=270000", run("checkout alice SALE10 SHIP0"));
            assertEquals("SALE10 uses=1 discount=30000\nSHIP0 uses=1 discount=0", run("report discounts"));
        }

        @Test
        void shipCouponAlreadyUsedAfterCombinedOrder() {
            assertEquals("OK order 1 total=270000", run("checkout alice SALE10 SHIP0"));
            run("cart add alice SKU1 1");
            assertEquals("ERROR COUPON_ALREADY_USED", run("checkout alice SHIP0"));
        }
    }

    @Nested
    @DisplayName("CR11: chuỗi kiểm tra trước checkout")
    class Cr11CheckoutRules {

        // ===== BẢO TRÌ =====

        @Test
        void maintenanceBlocksCheckout() {
            run("cart add alice SKU1 1");
            assertEquals("OK maintenance on", run("shop maintenance on"));
            assertEquals("ERROR SHOP_CLOSED", run("checkout alice"));
            // cart show là xem giá, không chạy luật mới
            assertEquals(breakdown(150000, 0, 30000, 180000), run("cart show alice"));
        }

        @Test
        void maintenanceOffAllowsCheckout() {
            run("cart add alice SKU1 1");
            run("shop maintenance on");
            assertEquals("OK maintenance off", run("shop maintenance off"));
            assertEquals("OK order 1 total=180000", run("checkout alice"));
        }

        // ===== KHÁCH BỊ KHOÁ =====

        @Test
        void blockedCustomerCannotCheckout() {
            run("cart add alice SKU1 1");
            assertEquals("OK customer alice blocked", run("customer block alice"));
            assertEquals("ERROR CUSTOMER_BLOCKED", run("checkout alice"));
            assertEquals("OK customer alice unblocked", run("customer unblock alice"));
            assertEquals("OK order 1 total=180000", run("checkout alice"));
        }

        @Test
        void blockCustomerWhoNeverBought() {
            run("customer block bob");
            run("cart add bob SKU1 1");
            assertEquals("ERROR CUSTOMER_BLOCKED", run("checkout bob"));
        }

        // ===== GIỚI HẠN SỐ LƯỢNG =====

        @Test
        void quantityLimitExceeded() {
            assertEquals("OK product SKU1 limit 2", run("product limit SKU1 2"));
            run("cart add alice SKU1 3");
            assertEquals("ERROR QUANTITY_LIMIT_EXCEEDED", run("checkout alice"));
            // đúng bằng giới hạn thì được
            run("cart remove alice SKU1");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=330000", run("checkout alice"));
        }

        @Test
        void quantityLimitZeroMeansNone() {
            run("product limit SKU1 2");
            run("product limit SKU1 0");
            run("cart add alice SKU1 3");
            assertEquals("OK order 1 total=480000", run("checkout alice"));
        }

        @Test
        void quantityLimitUnknownProduct() {
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("product limit NOPE 2"));
        }

        @Test
        void negativeQuantityLimitIsRejected() {
            assertEquals("ERROR INVALID_QUANTITY", run("product limit SKU1 -1"));
        }

        // ===== ĐƠN ĐẦU TIÊN =====

        @Test
        void firstOrderLimit() {
            run("product add TV Tivi 1000000 10");
            run("cart add alice TV 4");            // 4000000 + 30000
            assertEquals("ERROR FIRST_ORDER_LIMIT", run("checkout alice"));
            assertEquals("ERROR ORDER_NOT_FOUND", run("order show 1"));
        }

        @Test
        void firstOrderExactlyAtLimit() {
            run("product add TV Tivi 2970000 10");
            run("cart add alice TV 1");            // 2970000 + 30000, đúng 3000000: không vượt
            assertEquals("OK order 1 total=3000000", run("checkout alice"));
        }

        @Test
        void secondOrderHasNoLimit() {
            run("product add TV Tivi 1000000 10");
            run("cart add alice SKU1 1");
            run("checkout alice");                 // đơn 1
            run("cart add alice TV 4");
            assertEquals("OK order 2 total=4030000", run("checkout alice"));
        }

        // ===== THỨ TỰ =====

        @Test
        void checkOrderMaintenanceFirst() {
            run("shop maintenance on");
            assertEquals("ERROR SHOP_CLOSED", run("checkout alice"));   // giỏ rỗng
        }

        // Vi phạm nhiều luật cùng lúc rồi gỡ dần: mỗi lần chỉ thấy luật đứng trước nhất
        @Test
        void orderOfChecksBeforePricing() {
            run("product add TV Tivi 1000000 5");
            run("cart add alice TV 4");
            run("cart add bob TV 2");
            run("checkout bob");                   // còn 3 TV, không đủ cho alice
            run("product limit TV 3");
            run("customer block alice");
            run("shop maintenance on");
            assertEquals("ERROR SHOP_CLOSED", run("checkout alice NOPE"));
            run("shop maintenance off");
            assertEquals("ERROR CUSTOMER_BLOCKED", run("checkout alice NOPE"));
            run("customer unblock alice");
            assertEquals("ERROR QUANTITY_LIMIT_EXCEEDED", run("checkout alice NOPE"));
            run("product limit TV 0");
            assertEquals("ERROR OUT_OF_STOCK", run("checkout alice NOPE"));
        }

        @Test
        void orderOfChecksAfterPricing() {
            run("product add TV Tivi 1000000 5");
            run("cart add alice TV 4");
            run("payment set fail");
            assertEquals("ERROR COUPON_NOT_FOUND", run("checkout alice NOPE"));
            assertEquals("ERROR FIRST_ORDER_LIMIT", run("checkout alice"));
        }

        @Test
        void checkOrderEmptyBeforeBlocked() {
            run("customer block alice");
            assertEquals("ERROR CART_EMPTY", run("checkout alice"));    // giỏ rỗng
        }
    }

    @Nested
    @DisplayName("CR10: nhiều phương thức giao hàng")
    class Cr10ShippingMethods {

        @BeforeEach
        void addCart() {
            run("cart add alice SKU1 2");   // tiền hàng 300000, tổng số lượng 2
        }

        @Test
        void defaultIsStandard() {
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));
        }

        @Test
        void setShippingMethod() {
            assertEquals("OK shipping alice EXPRESS", run("cart shipping alice EXPRESS"));
        }

        @Test
        void unknownShippingMethod() {
            assertEquals("ERROR SHIPPING_METHOD_NOT_FOUND", run("cart shipping alice ROCKET"));
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));
        }

        @Test
        void expressFee() {
            run("cart shipping alice EXPRESS");
            // 40000 + 5000 × 2
            assertEquals(breakdown(300000, 0, 50000, 350000), run("cart show alice"));
            assertEquals("OK order 1 total=350000", run("checkout alice"));
        }

        @Test
        void expressCountsAllItems() {
            run("cart add alice SKU2 1");   // tổng số lượng 3, tiền hàng 700000
            run("cart shipping alice EXPRESS");
            // 40000 + 5000 × 3
            assertEquals(breakdown(700000, 0, 55000, 755000), run("cart show alice"));
        }

        @Test
        void pickupIsFree() {
            run("cart shipping alice PICKUP");
            assertEquals(breakdown(300000, 0, 0, 300000), run("cart show alice"));
            assertEquals("OK order 1 total=300000", run("checkout alice"));
        }

        @Test
        void freeshipWithExpress() {
            run("coupon add SHIP FREESHIP 0 0 " + FUTURE + " 0 100");
            run("cart shipping alice EXPRESS");
            // 50000 - 30000
            assertEquals(breakdown(300000, 0, 20000, 320000), run("cart show alice SHIP"));
            assertEquals("OK order 1 total=320000", run("checkout alice SHIP"));
        }

        @Test
        void freeshipWithPickupNotApplicable() {
            run("coupon add SHIP FREESHIP 0 0 " + FUTURE + " 0 100");
            run("cart shipping alice PICKUP");
            assertEquals("ERROR COUPON_NOT_APPLICABLE", run("cart show alice SHIP"));
            assertEquals("ERROR COUPON_NOT_APPLICABLE", run("checkout alice SHIP"));
            assertEquals("ERROR ORDER_NOT_FOUND", run("order show 1"));
        }

        @Test
        void methodResetsAfterCheckout() {
            run("cart shipping alice EXPRESS");
            run("checkout alice");
            run("cart add alice SKU1 1");
            assertEquals(breakdown(150000, 0, 30000, 180000), run("cart show alice"));
        }

        @Test
        void orderRemembersMethod() {
            run("cart shipping alice EXPRESS");
            run("checkout alice");
            assertTrue(run("report export json").contains("\"shippingMethod\":\"EXPRESS\""));
        }
    }

    @Nested
    @DisplayName("CR5: cổng thanh toán QuickPay")
    class Cr5QuickPay {

        @Test
        void switchGatewayCommand() {
            assertEquals("OK payment gateway quickpay", run("payment gateway quickpay"));
        }

        @Test
        void unknownGatewayKeepsTheCurrentOne() {
            assertEquals("ERROR PAYMENT_GATEWAY_NOT_FOUND", run("payment gateway momo"));
            run("payment set ok");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=330000", run("checkout alice"));
        }

        @Test
        void quickPayOk() {
            assertEquals("OK payment gateway quickpay", run("payment gateway quickpay"));
            run("payment set ok");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=330000", run("checkout alice"));
        }

        @Test
        void quickPayFailChangesNothing() {
            run("payment gateway quickpay");
            run("payment set fail");
            run("cart add alice SKU1 2");
            assertEquals("ERROR PAYMENT_FAILED", run("checkout alice"));
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("ERROR ORDER_NOT_FOUND", run("order show 1"));
        }

        @Test
        void zeroTotalWithQuickPayDoesNotCallGateway() {
            run("payment gateway quickpay");
            run("payment set fail");
            run("coupon add GIAM500K FIXED 500000 0 " + FUTURE + " 0 100");
            run("coupon add SHIP0 FREESHIP 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            // tổng 0đ: không gọi cổng, nên chế độ fail không ảnh hưởng
            assertEquals("OK order 1 total=0", run("checkout alice GIAM500K SHIP0"));
        }

        @Test
        void zeroTotalWithFakePayFailModeStillSucceeds() {
            run("payment set fail");
            run("coupon add GIAM500K FIXED 500000 0 " + FUTURE + " 0 100");
            run("coupon add SHIP0 FREESHIP 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=0", run("checkout alice GIAM500K SHIP0"));
        }

        @Test
        void switchBackToFakePay() {
            run("payment gateway quickpay");
            assertEquals("OK payment gateway fakepay", run("payment gateway fakepay"));
            run("payment set ok");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=330000", run("checkout alice"));
        }
    }

    @Nested
    @DisplayName("CR8: log, retry và cache")
    class Cr8LogRetryCache {

        // ===== LOG =====

        @Test
        void logEmptyAtStart() {
            assertEquals("", run("log show"));
        }

        @Test
        void logCheckout() {
            run("cart add alice SKU1 2");
            run("checkout alice");
            assertEquals(String.join("\n",
                    "PAY fakepay amount=330000 attempt=1 OK",
                    "EMAIL confirm alice order=1 attempt=1 OK",
                    "SMS confirm alice order=1 attempt=1 OK"), run("log show"));
        }

        // ===== RETRY =====

        @Test
        void payRetrySucceeds() {
            assertEquals("OK payment down 2", run("payment set down 2"));
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=330000", run("checkout alice"));
            assertEquals(String.join("\n",
                    "PAY fakepay amount=330000 attempt=1 DOWN",
                    "PAY fakepay amount=330000 attempt=2 DOWN",
                    "PAY fakepay amount=330000 attempt=3 OK",
                    "EMAIL confirm alice order=1 attempt=1 OK",
                    "SMS confirm alice order=1 attempt=1 OK"), run("log show"));
        }

        @Test
        void payRetryGivesUp() {
            run("payment set down 3");
            run("cart add alice SKU1 2");
            assertEquals("ERROR PAYMENT_FAILED", run("checkout alice"));
            assertEquals(String.join("\n",
                    "PAY fakepay amount=330000 attempt=1 DOWN",
                    "PAY fakepay amount=330000 attempt=2 DOWN",
                    "PAY fakepay amount=330000 attempt=3 DOWN"), run("log show"));
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));
            assertEquals("ERROR ORDER_NOT_FOUND", run("order show 1"));
        }

        @Test
        void payDeclinedNoRetry() {
            run("payment set fail");
            run("cart add alice SKU1 2");
            assertEquals("ERROR PAYMENT_FAILED", run("checkout alice"));
            assertEquals("PAY fakepay amount=330000 attempt=1 DECLINED", run("log show"));
        }

        @Test
        void quickPayRetry() {
            run("payment gateway quickpay");
            run("payment set down 1");
            run("cart add alice SKU1 1");
            assertEquals("OK order 1 total=180000", run("checkout alice"));
            assertEquals(String.join("\n",
                    "PAY quickpay amount=180000 attempt=1 DOWN",
                    "PAY quickpay amount=180000 attempt=2 OK",
                    "EMAIL confirm alice order=1 attempt=1 OK",
                    "SMS confirm alice order=1 attempt=1 OK"), run("log show"));
        }

        // ===== CACHE =====

        @Test
        void productShowReadsOnce() {
            assertEquals("OK stats reset", run("stats reset"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("product-queries 1", run("stats product-queries"));
        }

        @Test
        void checkoutReadsEachSkuOnce() {
            run("stats reset");
            run("cart add alice SKU1 2");
            run("cart add alice SKU2 1");
            run("cart show alice");
            run("checkout alice");
            assertEquals("product-queries 2", run("stats product-queries"));
        }

        @Test
        void cacheSeesStockChange() {
            run("cart add alice SKU1 2");
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            run("checkout alice");
            assertEquals("SKU1 Ao-thun 150000 8", run("product show SKU1"));
        }

        @Test
        void cacheSeesNewLimit() {
            run("cart add alice SKU1 3");
            run("product limit SKU1 2");
            assertEquals("ERROR QUANTITY_LIMIT_EXCEEDED", run("checkout alice"));
        }

        @Test
        void cacheSeesNewProduct() {
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("product show NEW"));
            assertEquals("OK product NEW", run("product add NEW Mu 50000 3"));
            assertEquals("NEW Mu 50000 3", run("product show NEW"));
        }
    }

    @Nested
    @DisplayName("CR7: huỷ đơn và hoàn tiền")
    class Cr7CancelOrder {

        @Test
        void cancelPaidOrder() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            assertEquals("OK order 1 CANCELLED", run("order cancel 1"));
            assertEquals("order 1 alice CANCELLED total=180000", run("order show 1"));
        }

        @Test
        void cancelUnknownOrder() {
            assertEquals("ERROR ORDER_NOT_FOUND", run("order cancel 99"));
        }

        @Test
        void cannotCancelShipping() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            run("order ship 1");
            assertEquals("ERROR INVALID_STATUS", run("order cancel 1"));
            assertEquals("order 1 alice SHIPPING total=180000", run("order show 1"));
        }

        @Test
        void cannotCancelTwice() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            run("order cancel 1");
            assertEquals("ERROR INVALID_STATUS", run("order cancel 1"));
        }

        @Test
        void cannotShipCancelled() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            run("order cancel 1");
            assertEquals("ERROR INVALID_STATUS", run("order ship 1"));
            assertEquals("order 1 alice CANCELLED total=180000", run("order show 1"));
        }

        @Test
        void cannotShipTwice() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            run("order ship 1");
            assertEquals("ERROR INVALID_STATUS", run("order ship 1"));
        }

        @Test
        void cannotCompletePaidOrder() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            assertEquals("ERROR INVALID_STATUS", run("order complete 1"));
            assertEquals("order 1 alice PAID total=180000", run("order show 1"));
        }

        @Test
        void cancelRestoresStock() {
            run("cart add alice SKU1 2");
            run("cart add alice SKU2 1");
            run("checkout alice");
            assertEquals("SKU1 Ao-thun 150000 8", run("product show SKU1"));
            assertEquals("SKU2 Quan-jean 400000 4", run("product show SKU2"));

            run("order cancel 1");
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("SKU2 Quan-jean 400000 5", run("product show SKU2"));
        }

        @Test
        void cancelFreesCoupon() {
            // mã chỉ dùng được 1 lượt trên toàn hệ thống
            run("coupon add ONE FIXED 20000 0 " + FUTURE + " 0 1");

            run("cart add alice SKU1 1");
            assertEquals("OK order 1 total=160000", run("checkout alice ONE"));
            run("order cancel 1");

            // lượt được trả lại: khách khác dùng được
            run("cart add bob SKU1 1");
            assertEquals("OK order 2 total=160000", run("checkout bob ONE"));
            run("order cancel 2");

            // alice dùng lại được mã mình đã dùng ở đơn đã huỷ
            run("cart add alice SKU1 1");
            assertEquals("OK order 3 total=160000", run("checkout alice ONE"));
        }

        @Test
        void refundFailChangesNothing() {
            run("cart add alice SKU1 2");
            run("checkout alice");
            run("payment set fail");
            assertEquals("ERROR REFUND_FAILED", run("order cancel 1"));
            assertEquals("order 1 alice PAID total=330000", run("order show 1"));
            assertEquals("SKU1 Ao-thun 150000 8", run("product show SKU1"));
        }

        @Test
        void quickPayOrderCannotBeCancelled() {
            run("payment gateway quickpay");
            run("cart add alice SKU1 1");
            assertEquals("OK order 1 total=180000", run("checkout alice"));

            // đổi cổng sau khi mua: hoàn tiền vẫn phải đi theo cổng của đơn
            run("payment gateway fakepay");
            assertEquals("ERROR REFUND_NOT_SUPPORTED", run("order cancel 1"));
            assertEquals("order 1 alice PAID total=180000", run("order show 1"));
            assertEquals("SKU1 Ao-thun 150000 9", run("product show SKU1"));
        }

        @Test
        void reportsExcludeCancelled() {
            addSale10();
            run("cart add alice SKU1 2");
            run("checkout alice SALE10");          // đơn 1: 300000, giảm 30000
            run("cart add bob SKU2 1");
            run("checkout bob");                   // đơn 2: 430000
            run("order cancel 1");

            assertEquals("revenue " + TODAY + " orders=1 total=430000", run("report revenue " + TODAY));
            assertEquals("SKU2 qty=1", run("report top-products 5"));
            assertEquals("", run("report discounts"));
        }

        @Test
        void cancelIsLogged() {
            run("cart add alice SKU1 2");
            run("checkout alice");
            run("payment set down 1");
            assertEquals("OK order 1 CANCELLED", run("order cancel 1"));
            assertEquals(String.join("\n",
                    "PAY fakepay amount=330000 attempt=1 OK",
                    "EMAIL confirm alice order=1 attempt=1 OK",
                    "SMS confirm alice order=1 attempt=1 OK",
                    "REFUND fakepay amount=330000 attempt=1 DOWN",
                    "REFUND fakepay amount=330000 attempt=2 OK",
                    "EMAIL cancel alice order=1 attempt=1 OK",
                    "SMS cancel alice order=1 attempt=1 OK"), run("log show"));
        }

        @Test
        void zeroTotalOrderCancelsWithoutGateway() {
            run("payment gateway quickpay");
            run("coupon add GIAM500K FIXED 500000 0 " + FUTURE + " 0 100");
            run("coupon add SHIP0 FREESHIP 0 0 " + FUTURE + " 0 100");
            run("cart add alice SKU1 2");
            run("checkout alice GIAM500K SHIP0");
            // không có gì để hoàn, nên QuickPay không hoàn tiền được cũng không sao
            assertEquals("OK order 1 CANCELLED", run("order cancel 1"));
        }

        @Test
        void cancelledOrderDoesNotLiftFirstOrderLimit() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            run("order cancel 1");

            run("cart add alice SKU1 10");
            run("cart add alice SKU2 5");
            assertEquals("ERROR FIRST_ORDER_LIMIT", run("checkout alice"));
        }
    }

    @Nested
    @DisplayName("CR6: gửi SMS và cộng điểm thưởng")
    class Cr6NotificationsAndPoints {

        @Test
        void pointsAfterCheckout() {
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=330000", run("checkout alice"));
            assertEquals("points alice 33", run("points show alice"));
        }

        @Test
        void pointsAccumulate() {
            run("cart add alice SKU1 2");
            run("checkout alice");
            run("cart add alice SKU1 1");
            assertEquals("OK order 2 total=180000", run("checkout alice"));
            assertEquals("points alice 51", run("points show alice"));
        }

        @Test
        void pointsUnknownCustomer() {
            assertEquals("points bob 0", run("points show bob"));
        }

        @Test
        void smsFailDoesNotBreakCheckout() {
            assertEquals("OK sms fail", run("sms set fail"));
            run("cart add bob SKU1 1");
            assertEquals("OK order 1 total=180000", run("checkout bob"));
            assertEquals("order 1 bob PAID total=180000", run("order show 1"));
            assertEquals("points bob 18", run("points show bob"));
        }

        @Test
        void paymentFailGivesNoPoints() {
            run("payment set fail");
            run("cart add carol SKU1 1");
            assertEquals("ERROR PAYMENT_FAILED", run("checkout carol"));
            assertEquals("points carol 0", run("points show carol"));
        }

        @Test
        void blockingKeepsPoints() {
            run("cart add alice SKU1 2");
            run("checkout alice");
            run("customer block alice");
            assertEquals("points alice 33", run("points show alice"));
        }

        @Test
        void cancelRemovesPoints() {
            run("cart add alice SKU1 2");
            run("checkout alice");                 // đơn 1: 330000 → 33 điểm
            run("cart add alice SKU1 1");
            run("checkout alice");                 // đơn 2: 180000 → 18 điểm
            run("order cancel 1");
            assertEquals("points alice 18", run("points show alice"));
        }

        @Test
        void smsRetryGivesUp() {
            assertEquals("OK sms down 5", run("sms set down 5"));
            run("cart add alice SKU1 1");
            assertEquals("OK order 1 total=180000", run("checkout alice"));
            assertEquals(String.join("\n",
                    "PAY fakepay amount=180000 attempt=1 OK",
                    "EMAIL confirm alice order=1 attempt=1 OK",
                    "SMS confirm alice order=1 attempt=1 DOWN",
                    "SMS confirm alice order=1 attempt=2 DOWN",
                    "SMS confirm alice order=1 attempt=3 DOWN"), run("log show"));
        }

        @Test
        void smsRetrySucceeds() {
            run("sms set down 1");
            run("cart add alice SKU1 1");
            run("checkout alice");
            assertEquals(String.join("\n",
                    "PAY fakepay amount=180000 attempt=1 OK",
                    "EMAIL confirm alice order=1 attempt=1 OK",
                    "SMS confirm alice order=1 attempt=1 DOWN",
                    "SMS confirm alice order=1 attempt=2 OK"), run("log show"));
        }
    }

    @Nested
    @DisplayName("CR9: xuất JSON và sửa CSV")
    class Cr9Export {

        // JSON của một đơn 1 × SKU1, không mã, trả bằng fakepay
        // customer truyền vào phải là dạng ĐÃ escape theo JSON
        private String oneShirtJson(int id, String customer, String status) {
            return "{\"id\":" + id + ",\"date\":\"" + TODAY + "\",\"customer\":\"" + customer + "\",\"status\":\"" + status + "\","
                    + "\"subtotal\":150000,\"discount\":0,\"shipping\":30000,\"shippingMethod\":\"STANDARD\",\"total\":180000,"
                    + "\"paymentGateway\":\"fakepay\",\"coupons\":[],"
                    + "\"lines\":[{\"sku\":\"SKU1\",\"quantity\":1,\"unitPrice\":150000}]}";
        }

        @Test
        void exportJsonEmpty() {
            assertEquals("[]", run("report export json"));
        }

        @Test
        void exportJsonOneOrder() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            assertEquals("[" + oneShirtJson(1, "alice", "PAID") + "]", run("report export json"));
        }

        @Test
        void exportJsonCouponsAndLines() {
            addSale10();
            run("coupon add SHIP FREESHIP 0 0 " + FUTURE + " 0 100");
            // thêm SKU2 trước, truyền SHIP trước: kết quả vẫn phải sắp theo SKU và theo mã
            run("cart add alice SKU2 1");
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=650000", run("checkout alice SHIP SALE10"));

            String expected = "[{\"id\":1,\"date\":\"" + TODAY + "\",\"customer\":\"alice\",\"status\":\"PAID\","
                    + "\"subtotal\":700000,\"discount\":50000,\"shipping\":0,\"shippingMethod\":\"STANDARD\",\"total\":650000,"
                    + "\"paymentGateway\":\"fakepay\",\"coupons\":[\"SALE10\",\"SHIP\"],"
                    + "\"lines\":[{\"sku\":\"SKU1\",\"quantity\":2,\"unitPrice\":150000},"
                    + "{\"sku\":\"SKU2\",\"quantity\":1,\"unitPrice\":400000}]}]";
            assertEquals(expected, run("report export json"));
        }

        @Test
        void exportJsonIncludesCancelled() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            run("cart add bob SKU1 1");
            run("checkout bob");
            run("order cancel 1");
            assertEquals("[" + oneShirtJson(1, "alice", "CANCELLED") + "," + oneShirtJson(2, "bob", "PAID") + "]",
                    run("report export json"));
        }

        @Test
        void exportJsonEscapesQuote() {
            run("cart add a\"b SKU1 1");
            run("checkout a\"b");
            // khách tên a"b → trong JSON là "a\"b"
            assertEquals("[" + oneShirtJson(1, "a\\\"b", "PAID") + "]", run("report export json"));
        }

        @Test
        void exportCsvHasStatus() {
            run("cart add alice SKU1 1");
            run("checkout alice");
            run("cart add bob SKU1 1");
            run("checkout bob");
            run("order cancel 1");
            String expected = "order_id,date,customer,subtotal,discount,shipping,total,status\n"
                    + "1," + TODAY + ",alice,150000,0,30000,180000,CANCELLED\n"
                    + "2," + TODAY + ",bob,150000,0,30000,180000,PAID";
            assertEquals(expected, run("report export csv"));
        }

        @Test
        void exportCsvEscapes() {
            run("cart add x,y SKU1 1");
            run("checkout x,y");
            run("cart add a\"b SKU1 1");
            run("checkout a\"b");
            // x,y → "x,y"      a"b → "a""b"
            String expected = "order_id,date,customer,subtotal,discount,shipping,total,status\n"
                    + "1," + TODAY + ",\"x,y\",150000,0,30000,180000,PAID\n"
                    + "2," + TODAY + ",\"a\"\"b\",150000,0,30000,180000,PAID";
            assertEquals(expected, run("report export csv"));
        }

        @Test
        void exportUnknownFormat() {
            assertEquals("ERROR UNKNOWN_COMMAND", run("report export xml"));
        }
    }

    @Nested
    @DisplayName("CR13: đổi giá hàng loạt và hoàn tác")
    class Cr13PriceChanges {

        // ===== ĐỔI GIÁ =====

        @Test
        void setPrice() {
            assertEquals("OK price SKU1 120000", run("price set SKU1 120000"));
            assertEquals("SKU1 Ao-thun 120000 10", run("product show SKU1"));
        }

        @Test
        void setPriceUnknownProduct() {
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("price set NOPE 120000"));
        }

        @Test
        void setPriceInvalid() {
            assertEquals("ERROR INVALID_PRICE", run("price set SKU1 0"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
        }

        @Test
        void discountSeveral() {
            assertEquals("OK price discount 10% 2 products", run("price discount 10 SKU1 SKU2"));
            assertEquals("SKU1 Ao-thun 135000 10", run("product show SKU1"));
            assertEquals("SKU2 Quan-jean 360000 5", run("product show SKU2"));
        }

        @Test
        void discountAll() {
            run("product add SKU3 Mu 50000 3");
            assertEquals("OK price discount 20% 3 products", run("price discount 20 all"));
            assertEquals("SKU1 Ao-thun 120000 10", run("product show SKU1"));
            assertEquals("SKU2 Quan-jean 320000 5", run("product show SKU2"));
            assertEquals("SKU3 Mu 40000 3", run("product show SKU3"));
        }

        @Test
        void discountIsAllOrNothing() {
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("price discount 10 SKU1 NOPE"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            // lô thất bại không vào lịch sử
            assertEquals("ERROR NOTHING_TO_UNDO", run("price undo"));
        }

        @Test
        void discountInvalidPercent() {
            assertEquals("ERROR INVALID_PERCENT", run("price discount 0 SKU1"));
            assertEquals("ERROR INVALID_PERCENT", run("price discount 95 SKU1"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
        }

        // ===== HOÀN TÁC, LÀM LẠI =====

        @Test
        void undoRestoresExactPrice() {
            run("product add ODD Le 99999 5");
            run("price discount 10 ODD");
            assertEquals("ODD Le 89999 5", run("product show ODD"));       // 89999,1 làm tròn xuống
            assertEquals("OK undo discount 10% 1 products", run("price undo"));
            assertEquals("ODD Le 99999 5", run("product show ODD"));       // không phải 89999 / 0,9
        }

        @Test
        void undoSeveralSteps() {
            run("price set SKU1 120000");
            run("price discount 10 all");
            assertEquals("SKU1 Ao-thun 108000 10", run("product show SKU1"));

            assertEquals("OK undo discount 10% 2 products", run("price undo"));
            assertEquals("SKU1 Ao-thun 120000 10", run("product show SKU1"));
            assertEquals("SKU2 Quan-jean 400000 5", run("product show SKU2"));

            assertEquals("OK undo set SKU1 120000", run("price undo"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));

            assertEquals("ERROR NOTHING_TO_UNDO", run("price undo"));
        }

        @Test
        void undoWholeBatch() {
            run("price discount 10 SKU1 SKU2");
            run("price undo");
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("SKU2 Quan-jean 400000 5", run("product show SKU2"));
        }

        @Test
        void redoAfterUndo() {
            run("price set SKU1 120000");
            run("price undo");
            assertEquals("OK redo set SKU1 120000", run("price redo"));
            assertEquals("SKU1 Ao-thun 120000 10", run("product show SKU1"));
            assertEquals("ERROR NOTHING_TO_REDO", run("price redo"));
        }

        @Test
        void newChangeClearsRedo() {
            run("price set SKU1 120000");
            run("price undo");
            run("price discount 50 SKU2");
            assertEquals("ERROR NOTHING_TO_REDO", run("price redo"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("SKU2 Quan-jean 200000 5", run("product show SKU2"));
        }

        // ===== ẢNH HƯỞNG TỚI PHẦN KHÁC =====

        @Test
        void undoDoesNotTouchOrders() {
            run("price discount 10 SKU1");         // 135000
            run("cart add alice SKU1 2");
            assertEquals("OK order 1 total=300000", run("checkout alice"));   // 270000 + 30000
            run("price undo");

            // giá về cũ, nhưng kho vẫn là kho sau khi bán
            assertEquals("SKU1 Ao-thun 150000 8", run("product show SKU1"));
            // đơn giữ giá lúc đặt
            assertEquals("order 1 alice PAID total=300000", run("order show 1"));
            String expected = "[{\"id\":1,\"date\":\"" + TODAY + "\",\"customer\":\"alice\",\"status\":\"PAID\"," + "\"subtotal\":270000,\"discount\":0,\"shipping\":30000,\"shippingMethod\":\"STANDARD\",\"total\":300000," + "\"paymentGateway\":\"fakepay\",\"coupons\":[]," + "\"lines\":[{\"sku\":\"SKU1\",\"quantity\":2,\"unitPrice\":135000}]}]";
            assertEquals(expected, run("report export json"));
        }

        @Test
        void cartUsesCurrentPrice() {
            run("cart add alice SKU1 2");
            run("price discount 10 SKU1");
            assertEquals(breakdown(270000, 0, 30000, 300000), run("cart show alice"));
        }

        @Test
        void cacheSeesNewPrice() {
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));   // SKU1 vào cache
            run("price set SKU1 120000");
            assertEquals("SKU1 Ao-thun 120000 10", run("product show SKU1"));
            run("price undo");
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            run("price redo");
            assertEquals("SKU1 Ao-thun 120000 10", run("product show SKU1"));
        }

        @Test
        void discountWithoutSkus() {
            assertEquals("ERROR INTERNAL_ERROR", run("price discount 10"));
            assertEquals("ERROR NOTHING_TO_UNDO", run("price undo"));
        }

        @Test
        void databaseErrorKeepsWholeBatch() throws Exception {
            // Database từ chối giá mới của SKU2, sau khi SKU1 đã được ghi
            try (Connection connection = DriverManager.getConnection(TEST_DB_URL); Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE products ADD CHECK (sku <> 'SKU2' OR price >= 400000)");
            }
            assertEquals("ERROR INTERNAL_ERROR", run("price discount 10 SKU1 SKU2"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
            assertEquals("ERROR NOTHING_TO_UNDO", run("price undo"));
        }
    }

    @Nested
    @DisplayName("CR14: flash sale theo khung giờ")
    class Cr14FlashSale {

        // Khung giờ rất rộng hoặc đã qua hẳn, để không phụ thuộc vào giờ chạy test. Mốc chính xác thì xem FlashSaleTest
        private static final String NOW = "2000-01-01T00:00 2099-12-31T00:00";
        private static final String ENDED = "2000-01-01T20:00 2000-01-01T22:00";
        private static final String LATER = "2099-12-30T20:00 2099-12-30T22:00";

        @Test
        void flashPriceInCartAndCheckout() {
            assertEquals("OK flash 30% 1 products " + NOW, run("flash add 30 " + NOW + " SKU1"));
            run("cart add alice SKU1 2");
            assertEquals(breakdown(210000, 0, 30000, 240000), run("cart show alice"));
            assertEquals("OK order 1 total=240000", run("checkout alice"));
        }

        @Test
        void flashNotStartedOrEnded() {
            run("flash add 30 " + ENDED + " SKU1");
            run("flash add 30 " + LATER + " SKU1");
            run("cart add alice SKU1 2");
            assertEquals(breakdown(300000, 0, 30000, 330000), run("cart show alice"));
        }

        @Test
        void flashOnlyForChosenSkus() {
            run("flash add 30 " + NOW + " SKU1");
            run("cart add alice SKU2 1");
            assertEquals(breakdown(400000, 0, 30000, 430000), run("cart show alice"));
        }

        @Test
        void flashAll() {
            assertEquals("OK flash 50% 2 products " + NOW, run("flash add 50 " + NOW + " all"));
            run("cart add alice SKU1 1");
            run("cart add alice SKU2 1");
            assertEquals(breakdown(275000, 0, 30000, 305000), run("cart show alice"));
        }

        @Test
        void flashRoundsDownPerItem() {
            run("product add ODD Le 99999 5");
            run("flash add 30 " + NOW + " ODD");
            run("cart add alice ODD 2");
            assertEquals(breakdown(139998, 0, 30000, 169998), run("cart show alice"));
        }

        @Test
        void overlappingFlashTakesTheBiggest() {
            run("flash add 50 " + NOW + " SKU1");
            run("flash add 30 " + NOW + " all");
            run("cart add alice SKU1 1");
            assertEquals(breakdown(75000, 0, 30000, 105000), run("cart show alice"));
        }

        @Test
        void couponOnFlashPrice() {
            addSale10();
            run("flash add 30 " + NOW + " SKU1");
            run("cart add alice SKU1 2");
            assertEquals(breakdown(210000, 21000, 30000, 219000), run("cart show alice SALE10"));
        }

        @Test
        void couponMinOrderOnFlashPrice() {
            run("coupon add MIN300 PERCENT 10 0 " + FUTURE + " 300000 100");
            run("flash add 30 " + NOW + " SKU1");
            run("cart add alice SKU1 2");
            assertEquals("ERROR COUPON_MIN_ORDER_NOT_MET", run("cart show alice MIN300"));
        }

        @Test
        void buyTwoGetOneOnFlashPrice() {
            run("coupon add B2G1 BUY2GET1 0 0 " + FUTURE + " 0 100");
            run("flash add 30 " + NOW + " SKU1");
            run("cart add alice SKU1 3");
            assertEquals(breakdown(315000, 105000, 30000, 240000), run("cart show alice B2G1"));
        }

        @Test
        void orderKeepsFlashPrice() {
            run("flash add 30 " + NOW + " SKU1");
            run("cart add alice SKU1 1");
            run("checkout alice");
            assertTrue(run("report export json").contains("\"unitPrice\":105000"));
            run("order cancel 1");
            assertTrue(run("log show").contains("REFUND fakepay amount=135000 attempt=1 OK"));
        }

        @Test
        void productShowKeepsListPrice() {
            assertEquals("OK flash 30% 1 products " + NOW, run("flash add 30 " + NOW + " SKU1"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
        }

        @Test
        void flashFollowsPriceChanges() {
            run("flash add 30 " + NOW + " SKU1");
            run("cart add alice SKU1 1");
            run("price set SKU1 100000");
            assertEquals(breakdown(70000, 0, 30000, 100000), run("cart show alice"));
            run("price undo");
            assertEquals(breakdown(105000, 0, 30000, 135000), run("cart show alice"));
            assertEquals("SKU1 Ao-thun 150000 10", run("product show SKU1"));
        }

        @Test
        void flashIsAllOrNothing() {
            assertEquals("ERROR PRODUCT_NOT_FOUND", run("flash add 30 " + NOW + " SKU1 NOPE"));
            run("cart add alice SKU1 1");
            assertEquals(breakdown(150000, 0, 30000, 180000), run("cart show alice"));
        }

        @Test
        void flashInvalidPercent() {
            assertEquals("ERROR INVALID_PERCENT", run("flash add 0 " + NOW + " SKU1"));
            assertEquals("ERROR INVALID_PERCENT", run("flash add 95 " + NOW + " SKU1"));
        }

        @Test
        void flashInvalidTimeRange() {
            assertEquals("ERROR INVALID_TIME_RANGE", run("flash add 30 2026-12-20T22:00 2026-12-20T20:00 SKU1"));
            assertEquals("ERROR INVALID_TIME_RANGE", run("flash add 30 2026-12-20T20:00 2026-12-20T20:00 SKU1"));
        }

        @Test
        void flashSurvivesRestart() {
            run("flash add 30 " + NOW + " SKU1");
            run("cart add alice SKU1 1");
            app = new Main(TEST_DB_URL);
            assertEquals(breakdown(105000, 0, 30000, 135000), run("cart show alice"));
        }
    }
}
