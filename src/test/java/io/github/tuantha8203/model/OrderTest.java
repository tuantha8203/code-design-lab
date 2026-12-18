package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.tuantha8203.builder.OrderBuilder.anOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    private static final OrderLine SHIRT = new OrderLine("SKU-AO", new Quantity(1), new Money(150000));

    @Test
    @DisplayName("Sửa list gốc thì đơn không đổi")
    void changingTheOriginalListDoesNotChangeTheOrder() {
        List<OrderLine> lines = new ArrayList<>(List.of(SHIRT));
        Order order = anOrder().withLines(lines).build();

        lines.clear();

        assertEquals(List.of(SHIRT), order.lines());
    }

    @Test
    @DisplayName("Không sửa được dòng hàng từ bên ngoài")
    void linesCannotBeModified() {
        Order order = anOrder().withLines(new ArrayList<>(List.of(SHIRT))).build();

        assertThrows(UnsupportedOperationException.class, () -> order.lines().clear());
    }

    @Test
    @DisplayName("withId trả về đơn mới, các field khác và đơn cũ giữ nguyên")
    void withIdReturnsNewOrder() {
        Order order = anOrder().build();

        Order saved = order.withId(7);

        assertEquals(7, saved.id());
        assertEquals(0, order.id());
        assertEquals(order, saved.withId(0));
    }
}
