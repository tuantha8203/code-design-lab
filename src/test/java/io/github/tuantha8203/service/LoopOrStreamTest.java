package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.OrderStatus;
import io.github.tuantha8203.model.Quantity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static io.github.tuantha8203.builder.OrderBuilder.anOrder;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.summingLong;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 * F6: cùng một bài toán viết bằng vòng lặp và bằng stream.
 * Code thật tính báo cáo bằng SQL, vì dữ liệu nằm ở database. Ở đây giả sử danh sách đơn đã có sẵn trong bộ nhớ.
 */
class LoopOrStreamTest {

    record Sold(String sku, long quantity) {
    }

    // ===== TOP SẢN PHẨM: VÒNG LẶP =====

    private static List<Sold> topByLoop(List<Order> orders, int limit) {
        Map<String, Long> quantityBySku = new HashMap<>();
        for (Order order : orders) {
            if (order.status() == OrderStatus.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.lines()) {
                quantityBySku.merge(line.sku(), (long) line.quantity().value(), Long::sum);
            }
        }
        List<Sold> sold = new ArrayList<>();
        for (Map.Entry<String, Long> entry : quantityBySku.entrySet()) {
            sold.add(new Sold(entry.getKey(), entry.getValue()));
        }
        sold.sort((a, b) -> {
            int byQuantity = Long.compare(b.quantity(), a.quantity());
            return byQuantity != 0 ? byQuantity : a.sku().compareTo(b.sku());
        });
        return sold.subList(0, Math.min(limit, sold.size()));
    }

    // ===== TOP SẢN PHẨM: STREAM =====

    private static List<Sold> topByStream(List<Order> orders, int limit) {
        return orders.stream()
                .filter(order -> order.status() != OrderStatus.CANCELLED)
                .flatMap(order -> order.lines().stream())
                .collect(groupingBy(OrderLine::sku, summingLong(line -> line.quantity().value())))
                .entrySet().stream()
                .map(entry -> new Sold(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingLong(Sold::quantity).reversed().thenComparing(Sold::sku))
                .limit(limit)
                .toList();
    }

    // ===== ÁP LẦN LƯỢT NHIỀU MÃ GIẢM %: VÒNG LẶP. Mã sau tính trên số tiền còn lại sau mã trước =====

    private static List<Long> discountsByLoop(long subtotal, List<Integer> percents) {
        List<Long> discounts = new ArrayList<>();
        long remaining = subtotal;
        for (int percent : percents) {
            long discount = remaining * percent / 100;
            discounts.add(discount);
            remaining -= discount;
        }
        return discounts;
    }

    // ===== ÁP LẦN LƯỢT NHIỀU MÃ GIẢM %: STREAM. Phải tự chế một kiểu để mang số tiền còn lại qua từng bước =====

    private record Progress(long remaining, List<Long> discounts) {

        Progress apply(int percent) {
            long discount = remaining * percent / 100;
            return new Progress(remaining - discount, Stream.concat(discounts.stream(), Stream.of(discount)).toList());
        }
    }

    private static List<Long> discountsByStream(long subtotal, List<Integer> percents) {
        return percents.stream()
                .reduce(new Progress(subtotal, List.of()), Progress::apply, (a, b) -> {
                    // reduce bắt phải có hàm gộp cho stream song song, mà bài toán này không gộp được
                    throw new UnsupportedOperationException();
                })
                .discounts();
    }

    // ===== HẾT =====

    private static Order order(OrderLine... lines) {
        return anOrder().withLines(List.of(lines)).build();
    }

    private static OrderLine line(String sku, int quantity) {
        return new OrderLine(sku, new Quantity(quantity), new Money(1000));
    }

    private static void assertBothTop(List<Sold> expected, List<Order> orders, int limit) {
        assertEquals(expected, topByLoop(orders, limit));
        assertEquals(expected, topByStream(orders, limit));
    }

    @Test
    @DisplayName("Cộng qua nhiều đơn, bỏ đơn đã hủy, bán bằng nhau thì xếp theo SKU")
    void topProducts() {
        List<Order> orders = List.of(
                order(line("B", 2), line("A", 1)),
                order(line("A", 1), line("C", 5)),
                order(line("D", 99)).withStatus(OrderStatus.CANCELLED));

        assertBothTop(List.of(new Sold("C", 5), new Sold("A", 2), new Sold("B", 2)), orders, 5);
        assertBothTop(List.of(new Sold("C", 5), new Sold("A", 2)), orders, 2);
    }

    @Test
    @DisplayName("Chưa có đơn nào")
    void noOrders() {
        assertBothTop(List.of(), List.of(), 5);
    }

    @Test
    @DisplayName("Nhiều mã giảm %: mã sau tính trên phần còn lại")
    void sequentialDiscounts() {
        // 10% của 100000, rồi 20% của 90000
        assertEquals(List.of(10000L, 18000L), discountsByLoop(100000, List.of(10, 20)));
        assertEquals(List.of(10000L, 18000L), discountsByStream(100000, List.of(10, 20)));
    }

    @Test
    @DisplayName("Java xếp SKU-B trước SKUA. Database đang dùng (en_US.utf8) xếp ngược lại, nên chuyển SQL sang stream có thể đổi thứ tự")
    void javaSortsSkusDifferentlyFromTheDatabase() {
        assertTrue("SKU-B".compareTo("SKUA") < 0);
    }
}
