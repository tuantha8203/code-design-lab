package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/*
 * Bài tập so sánh của plan F2. Cùng các loại mã, tổ chức code theo hai cách.
 * Điểm xuất phát của cả hai: 4 loại mã, 1 thao tác apply. Sau đó thêm:
 *   (a) loại mã mới PerItem: giảm một số tiền cho mỗi sản phẩm trong giỏ
 *   (b) thao tác mới describe: câu mô tả cho khách
 * Những chỗ phải thêm được đánh dấu (a) và (b).
 */
class ExtensionStylesTest {

    private static PriceBreakdown withDiscount(PriceBreakdown before, Money discount) {
        return new PriceBreakdown(before.subtotal(), discount.min(before.subtotal()), before.shipping());
    }

    private static PriceBreakdown withoutShipping(PriceBreakdown before) {
        return new PriceBreakdown(before.subtotal(), before.discount(), new Money(0));
    }

    private static Money freeThirds(List<OrderLine> lines) {
        Money free = new Money(0);
        for (OrderLine line : lines) {
            free = free.plus(line.unitPrice().times(line.quantity().value() / 3));
        }
        return free;
    }

    private static int itemCount(List<OrderLine> lines) {
        return lines.stream().mapToInt(line -> line.quantity().value()).sum();
    }

    // ===== Cách 1: OOP, gom theo hàng. Mỗi loại một class, chứa mọi thao tác =====
    static class ByType {

        interface Discount {
            PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines);

            String describe(); // (b)
        }

        record Percent(long percent) implements Discount {
            public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
                return withDiscount(before, before.subtotal().percent(percent));
            }

            public String describe() { // (b)
                return "Giảm " + percent + "%";
            }
        }

        record Fixed(Money amount) implements Discount {
            public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
                return withDiscount(before, amount);
            }

            public String describe() { // (b)
                return "Giảm " + amount.amount() + "đ";
            }
        }

        record FreeShip() implements Discount {
            public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
                return withoutShipping(before);
            }

            public String describe() { // (b)
                return "Miễn phí ship";
            }
        }

        record BuyTwoGetOne() implements Discount {
            public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
                return withDiscount(before, freeThirds(lines));
            }

            public String describe() { // (b)
                return "Mua 2 tặng 1";
            }
        }

        // (a) cả loại mới nằm gọn ở đây, không sửa gì phía trên
        record PerItem(Money amount) implements Discount {
            public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
                return withDiscount(before, amount.times(itemCount(lines)));
            }

            public String describe() {
                return "Giảm " + amount.amount() + "đ mỗi sản phẩm";
            }
        }
    }

    // ===== Cách 2: FP, gom theo cột. Loại chỉ là dữ liệu, mỗi thao tác là một hàm =====
    static class ByOperation {

        sealed interface Discount permits Percent, Fixed, FreeShip, BuyTwoGetOne, PerItem { // (a) thêm vào permits
        }

        record Percent(long percent) implements Discount {
        }

        record Fixed(Money amount) implements Discount {
        }

        record FreeShip() implements Discount {
        }

        record BuyTwoGetOne() implements Discount {
        }

        // (a)
        record PerItem(Money amount) implements Discount {
        }

        static PriceBreakdown apply(Discount discount, PriceBreakdown before, List<OrderLine> lines) {
            return switch (discount) {
                case Percent(long percent) -> withDiscount(before, before.subtotal().percent(percent));
                case Fixed(Money amount) -> withDiscount(before, amount);
                case FreeShip() -> withoutShipping(before);
                case BuyTwoGetOne() -> withDiscount(before, freeThirds(lines));
                case PerItem(Money amount) -> withDiscount(before, amount.times(itemCount(lines))); // (a)
            };
        }

        // (b) cả thao tác mới nằm gọn ở đây, không sửa gì phía trên
        static String describe(Discount discount) {
            return switch (discount) {
                case Percent(long percent) -> "Giảm " + percent + "%";
                case Fixed(Money amount) -> "Giảm " + amount.amount() + "đ";
                case FreeShip() -> "Miễn phí ship";
                case BuyTwoGetOne() -> "Mua 2 tặng 1";
                case PerItem(Money amount) -> "Giảm " + amount.amount() + "đ mỗi sản phẩm"; // (a)
            };
        }
    }

    // ===== Hai cách cho cùng kết quả =====

    // 3 x 150.000 + 1 x 50.000, phí ship 30.000
    private static final List<OrderLine> LINES = List.of(
            new OrderLine("SKU1", new Quantity(3), new Money(150000)),
            new OrderLine("SKU2", new Quantity(1), new Money(50000)));
    private static final PriceBreakdown BEFORE = new PriceBreakdown(new Money(500000), new Money(0), new Money(30000));

    private static void assertBoth(long discount, long shipping, String description, ByType.Discount byType, ByOperation.Discount byOperation) {
        PriceBreakdown expected = new PriceBreakdown(new Money(500000), new Money(discount), new Money(shipping));
        assertEquals(expected, byType.apply(BEFORE, LINES));
        assertEquals(expected, ByOperation.apply(byOperation, BEFORE, LINES));
        assertEquals(description, byType.describe());
        assertEquals(description, ByOperation.describe(byOperation));
    }

    @Test
    @DisplayName("4 loại mã ban đầu")
    void originalTypes() {
        assertBoth(50000, 30000, "Giảm 10%", new ByType.Percent(10), new ByOperation.Percent(10));
        assertBoth(70000, 30000, "Giảm 70000đ", new ByType.Fixed(new Money(70000)), new ByOperation.Fixed(new Money(70000)));
        assertBoth(0, 0, "Miễn phí ship", new ByType.FreeShip(), new ByOperation.FreeShip());
        assertBoth(150000, 30000, "Mua 2 tặng 1", new ByType.BuyTwoGetOne(), new ByOperation.BuyTwoGetOne());
    }

    @Test
    @DisplayName("Loại mã mới: giảm 5.000đ mỗi sản phẩm, giỏ có 4 cái")
    void addedType() {
        assertBoth(20000, 30000, "Giảm 5000đ mỗi sản phẩm", new ByType.PerItem(new Money(5000)), new ByOperation.PerItem(new Money(5000)));
    }
}
