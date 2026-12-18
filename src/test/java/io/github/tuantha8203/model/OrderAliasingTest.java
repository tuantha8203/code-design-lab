package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/*
 * Bài tập so sánh của plan F1. Các class Order ở đây là bản rút gọn, chỉ giữ danh sách dòng hàng.
 *
 * Kịch bản chung: hai đơn được tạo từ cùng một list (1 áo), rồi thêm quần vào đơn thứ nhất.
 * Đúng ra đơn thứ hai vẫn chỉ có 1 áo.
 */
class OrderAliasingTest {

    private static final OrderLine SHIRT = new OrderLine("SKU-AO", new Quantity(1), new Money(150000));
    private static final OrderLine JEANS = new OrderLine("SKU-QUAN", new Quantity(1), new Money(400000));

    private final List<OrderLine> shared = new ArrayList<>(List.of(SHIRT));

    // ===== Bản hở: giữ và trả ra chính con trỏ nhận được =====
    static class LeakyOrder {
        private final List<OrderLine> lines;

        LeakyOrder(List<OrderLine> lines) {
            this.lines = lines;
        }

        void addLine(OrderLine line) {
            lines.add(line);
        }

        List<OrderLine> getLines() {
            return lines;
        }
    }

    // ===== OOP: sửa được, nhưng chỉ qua addLine. Chép list ở cả đầu vào và đầu ra =====
    static class OopOrder {
        private final List<OrderLine> lines;

        OopOrder(List<OrderLine> lines) {
            this.lines = new ArrayList<>(lines);
        }

        void addLine(OrderLine line) {
            lines.add(line);
        }

        List<OrderLine> getLines() {
            return List.copyOf(lines);
        }
    }

    // ===== FP: không sửa được, withLine trả về đơn mới. Chỉ chép list một chỗ =====
    record FpOrder(List<OrderLine> lines) {
        FpOrder {
            lines = List.copyOf(lines);
        }

        FpOrder withLine(OrderLine line) {
            List<OrderLine> newLines = new ArrayList<>(lines);
            newLines.add(line);
            return new FpOrder(newLines);
        }
    }

    // ===== Bẫy: record quên List.copyOf =====
    record LeakyRecord(List<OrderLine> lines) {
    }

    @Nested
    @DisplayName("Bản hở: BUG")
    class Leaky {

        @Test
        @DisplayName("Thêm hàng vào đơn 1, đơn 2 cũng có thêm hàng")
        void changingOneOrderChangesTheOther() {
            LeakyOrder first = new LeakyOrder(shared);
            LeakyOrder second = new LeakyOrder(shared);

            first.addLine(JEANS);

            assertEquals(List.of(SHIRT, JEANS), second.getLines()); // đúng ra phải là List.of(SHIRT)
        }

        @Test
        @DisplayName("Bên ngoài xóa được hết hàng trong đơn")
        void callerCanEmptyTheOrder() {
            LeakyOrder order = new LeakyOrder(shared);

            order.getLines().clear();

            assertEquals(List.of(), order.getLines()); // đúng ra phải là List.of(SHIRT)
        }

        @Test
        @DisplayName("record quên List.copyOf cũng bị y như vậy")
        void recordWithoutCopyLeaksToo() {
            LeakyRecord order = new LeakyRecord(shared);

            shared.add(JEANS);

            assertEquals(List.of(SHIRT, JEANS), order.lines()); // đúng ra phải là List.of(SHIRT)
        }
    }

    @Nested
    @DisplayName("OOP: class tự giữ list riêng")
    class Oop {

        @Test
        @DisplayName("Thêm hàng vào đơn 1, đơn 2 không đổi")
        void ordersAreIndependent() {
            OopOrder first = new OopOrder(shared);
            OopOrder second = new OopOrder(shared);

            first.addLine(JEANS);

            assertEquals(List.of(SHIRT, JEANS), first.getLines());
            assertEquals(List.of(SHIRT), second.getLines());
        }

        @Test
        @DisplayName("Bên ngoài không xóa được hàng trong đơn")
        void callerCannotEmptyTheOrder() {
            OopOrder order = new OopOrder(shared);

            assertThrows(UnsupportedOperationException.class, () -> order.getLines().clear());
        }

        @Test
        @DisplayName("Hai biến cùng trỏ tới một đơn thì vẫn ảnh hưởng nhau")
        void twoVariablesShareOneOrder() {
            OopOrder order = new OopOrder(shared);
            OopOrder sameOrder = order;

            order.addLine(JEANS);

            assertEquals(List.of(SHIRT, JEANS), sameOrder.getLines());
        }
    }

    @Nested
    @DisplayName("FP: record bất biến")
    class Fp {

        @Test
        @DisplayName("Thêm hàng vào đơn 1, đơn 2 không đổi")
        void ordersAreIndependent() {
            FpOrder first = new FpOrder(shared);
            FpOrder second = new FpOrder(shared);

            FpOrder firstWithJeans = first.withLine(JEANS);

            assertEquals(List.of(SHIRT, JEANS), firstWithJeans.lines());
            assertEquals(List.of(SHIRT), second.lines());
        }

        @Test
        @DisplayName("Bên ngoài không xóa được hàng trong đơn")
        void callerCannotEmptyTheOrder() {
            FpOrder order = new FpOrder(shared);

            assertThrows(UnsupportedOperationException.class, () -> order.lines().clear());
        }

        @Test
        @DisplayName("Bẫy: gọi withLine mà quên nhận kết quả thì không có gì xảy ra")
        void ignoringTheResultDoesNothing() {
            FpOrder order = new FpOrder(shared);

            order.withLine(JEANS);

            assertEquals(List.of(SHIRT), order.lines());
        }
    }
}
