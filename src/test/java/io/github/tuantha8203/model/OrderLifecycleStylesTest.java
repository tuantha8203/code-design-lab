package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/*
 * Bài tập so sánh của plan F7: ba cách giữ luật vòng đời đơn hàng. Các class ở đây là bản rút gọn.
 *
 * Yêu cầu mới: thêm trạng thái "Đang hoàn tiền", PAID -> REFUNDING -> CANCELLED. Đổi sang REFUNDING trước khi gọi cổng thanh
 * toán, để chương trình có chết giữa chừng thì vẫn còn dấu vết.
 *
 * Chỗ nào phải thêm hoặc sửa cho yêu cầu mới thì có ghi "[mới]" ở cuối dòng đầu tiên.
 */
class OrderLifecycleStylesTest {

    private static ShopException invalid() {
        return new ShopException(ErrorCode.INVALID_STATUS);
    }

    private static void assertInvalid(Runnable action) {
        assertEquals(ErrorCode.INVALID_STATUS, assertThrows(ShopException.class, action::run).code());
    }

    // ===== A. State pattern: mỗi trạng thái một class, mặc định là từ chối =====
    interface State {
        default State ship() {
            throw invalid();
        }

        default State complete() {
            throw invalid();
        }

        default State cancel() {
            throw invalid();
        }

        default State refunded() { // [mới]
            throw invalid();
        }
    }

    record Paid() implements State {
        @Override
        public State ship() {
            return new Shipping();
        }

        @Override
        public State cancel() {
            return new Refunding(); // [mới]
        }
    }

    record Shipping() implements State {
        @Override
        public State complete() {
            return new Completed();
        }
    }

    record Completed() implements State {
    }

    record Cancelled() implements State {
    }

    record Refunding() implements State { // [mới]
        @Override
        public State refunded() {
            return new Cancelled();
        }
    }

    // ===== B. enum và một bảng chuyển trạng thái =====
    enum Status {
        PAID, SHIPPING, COMPLETED, CANCELLED,
        REFUNDING; // [mới]

        // Không có default, nên thêm trạng thái mà quên ở đây thì không biên dịch được
        private Set<Status> next() {
            return switch (this) {
                case PAID -> Set.of(SHIPPING, REFUNDING); // [mới]
                case SHIPPING -> Set.of(COMPLETED);
                case REFUNDING -> Set.of(CANCELLED); // [mới]
                case COMPLETED, CANCELLED -> Set.of();
            };
        }

        Status moveTo(Status target) {
            if (!next().contains(target)) {
                throw invalid();
            }
            return target;
        }
    }

    // ===== C. Mỗi trạng thái một kiểu, mang dữ liệu riêng. Hàm chỉ nhận đúng kiểu nó cần =====
    record Details(long id, String customer, Money total) {
    }

    sealed interface Order permits PaidOrder, ShippingOrder, CompletedOrder, CancelledOrder, RefundingOrder { // [mới]
        Details details();
    }

    record PaidOrder(Details details) implements Order {
    }

    record ShippingOrder(Details details) implements Order {
    }

    record CompletedOrder(Details details) implements Order {
    }

    record CancelledOrder(Details details, LocalDate cancelledOn) implements Order {
    }

    record RefundingOrder(Details details, String refundRef) implements Order { // [mới]
    }

    static ShippingOrder ship(PaidOrder order) {
        return new ShippingOrder(order.details());
    }

    static CompletedOrder complete(ShippingOrder order) {
        return new CompletedOrder(order.details());
    }

    static RefundingOrder startCancel(PaidOrder order) { // [mới]
        return new RefundingOrder(order.details(), "REFUND-" + order.details().id());
    }

    static CancelledOrder refunded(RefundingOrder order, LocalDate today) { // [mới]
        return new CancelledOrder(order.details(), today);
    }

    // Cửa ra: mọi chỗ cần tên trạng thái đều phải liệt kê đủ các kiểu
    static String nameOf(Order order) {
        return switch (order) {
            case PaidOrder _ -> "PAID";
            case ShippingOrder _ -> "SHIPPING";
            case CompletedOrder _ -> "COMPLETED";
            case CancelledOrder _ -> "CANCELLED";
            case RefundingOrder _ -> "REFUNDING"; // [mới]
        };
    }

    // Cửa vào: compiler không biết database trả về gì, nên vẫn phải kiểm tra lúc chạy
    static Order load(String status, Details details) {
        return switch (status) {
            case "PAID" -> new PaidOrder(details);
            case "SHIPPING" -> new ShippingOrder(details);
            case "COMPLETED" -> new CompletedOrder(details);
            case "CANCELLED" -> new CancelledOrder(details, LocalDate.of(2026, 6, 15));
            case "REFUNDING" -> new RefundingOrder(details, "REFUND-" + details.id()); // [mới]
            default -> throw new IllegalArgumentException(status);
        };
    }

    // Lệnh "order ship <id>" với phương án C
    static Order shipCommand(Order loaded) {
        if (loaded instanceof PaidOrder paid) {
            return ship(paid);
        }
        throw invalid();
    }

    private static final Details DETAILS = new Details(1, "alice", new Money(330000));
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Nested
    @DisplayName("A. State pattern")
    class StatePattern {

        @Test
        @DisplayName("Hủy phải qua REFUNDING")
        void cancelGoesThroughRefunding() {
            assertEquals(new Refunding(), new Paid().cancel());
            assertEquals(new Cancelled(), new Paid().cancel().refunded());
        }

        @Test
        @DisplayName("Bước sai thì biên dịch được, lúc chạy mới báo")
        void illegalMoveFailsAtRuntime() {
            assertInvalid(() -> new Cancelled().ship());
            assertInvalid(() -> new Refunding().ship());
        }
    }

    @Nested
    @DisplayName("B. enum và bảng chuyển")
    class EnumTable {

        @Test
        @DisplayName("Hủy phải qua REFUNDING")
        void cancelGoesThroughRefunding() {
            assertEquals(Status.CANCELLED, Status.PAID.moveTo(Status.REFUNDING).moveTo(Status.CANCELLED));
            assertInvalid(() -> Status.PAID.moveTo(Status.CANCELLED));
        }

        @Test
        @DisplayName("Bước sai thì biên dịch được, lúc chạy mới báo")
        void illegalMoveFailsAtRuntime() {
            assertInvalid(() -> Status.CANCELLED.moveTo(Status.SHIPPING));
            assertInvalid(() -> Status.REFUNDING.moveTo(Status.SHIPPING));
        }

        @Test
        @DisplayName("Đọc từ database: có sẵn valueOf và name, không cần tự viết")
        void comesWithNameMapping() {
            for (Status status : Status.values()) {
                assertEquals(status, Status.valueOf(status.name()));
            }
        }
    }

    @Nested
    @DisplayName("C. Mỗi trạng thái một kiểu")
    class TypePerState {

        @Test
        @DisplayName("Hủy phải qua REFUNDING, và mỗi kiểu mang dữ liệu riêng")
        void cancelGoesThroughRefunding() {
            RefundingOrder refunding = startCancel(new PaidOrder(DETAILS));
            assertEquals("REFUND-1", refunding.refundRef());
            assertEquals(TODAY, refunded(refunding, TODAY).cancelledOn());
        }

        @Test
        @DisplayName("Bước sai không viết ra được")
        void illegalMoveDoesNotCompile() {
            // ship(new CancelledOrder(DETAILS, TODAY)); // lỗi biên dịch: CancelledOrder cannot be converted to PaidOrder
            assertEquals("SHIPPING", nameOf(ship(new PaidOrder(DETAILS))));
        }

        @Test
        @DisplayName("Nhưng đơn đọc từ database lên thì vẫn phải kiểm tra lúc chạy")
        void loadedOrderStillNeedsARuntimeCheck() {
            assertEquals("SHIPPING", nameOf(shipCommand(load("PAID", DETAILS))));
            assertInvalid(() -> shipCommand(load("CANCELLED", DETAILS)));
        }
    }
}
