package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    private static final OrderLine SHIRT = new OrderLine("SKU-AO", new Quantity(1), new Money(150000));

    private static Order unsavedOrder(List<OrderLine> lines) {
        return new Order(0, "alice", "PAID", null, new Money(150000), new Money(0), new Money(30000), new Money(180000), LocalDate.of(2026, 1, 1), lines);
    }

    @Test
    @DisplayName("Sửa list gốc thì đơn không đổi")
    void changingTheOriginalListDoesNotChangeTheOrder() {
        List<OrderLine> lines = new ArrayList<>(List.of(SHIRT));
        Order order = unsavedOrder(lines);

        lines.clear();

        assertEquals(List.of(SHIRT), order.lines());
    }

    @Test
    @DisplayName("Không sửa được dòng hàng từ bên ngoài")
    void linesCannotBeModified() {
        Order order = unsavedOrder(List.of(SHIRT));

        assertThrows(UnsupportedOperationException.class, () -> order.lines().clear());
    }

    @Test
    @DisplayName("withId trả về đơn mới, các field khác và đơn cũ giữ nguyên")
    void withIdReturnsNewOrder() {
        Order order = unsavedOrder(List.of(SHIRT));

        Order saved = order.withId(7);

        assertEquals(7, saved.id());
        assertEquals(0, order.id());
        assertEquals(order, saved.withId(0));
    }
}
