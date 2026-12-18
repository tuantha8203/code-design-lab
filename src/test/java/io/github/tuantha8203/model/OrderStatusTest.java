package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Luật chuyển trạng thái của CR7
class OrderStatusTest {

    private record Move(OrderStatus from, OrderStatus to) {
    }

    @Test
    @DisplayName("Thử mọi cặp trạng thái: chỉ ba bước chuyển được phép")
    void onlyThreeMovesAreAllowed() {
        Set<Move> allowed = new HashSet<>();
        for (OrderStatus from : OrderStatus.values()) {
            for (OrderStatus to : OrderStatus.values()) {
                try {
                    assertEquals(to, from.moveTo(to));
                    allowed.add(new Move(from, to));
                } catch (ShopException e) {
                    assertEquals(ErrorCode.INVALID_STATUS, e.code());
                }
            }
        }

        assertEquals(Set.of(
                new Move(OrderStatus.PAID, OrderStatus.SHIPPING),
                new Move(OrderStatus.SHIPPING, OrderStatus.COMPLETED),
                new Move(OrderStatus.PAID, OrderStatus.CANCELLED)), allowed);
    }

    @Test
    @DisplayName("Tên lạ trong database thì báo lỗi, không âm thầm bỏ qua")
    void unknownNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> OrderStatus.valueOf("paid"));
    }
}
