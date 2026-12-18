package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Bảng chuyển trạng thái của CR7: mỗi test là một hành động, thử từ mọi trạng thái
class OrderStateTest {

    private static final OrderState PAID = new PaidState();
    private static final OrderState SHIPPING = new ShippingState();
    private static final OrderState COMPLETED = new CompletedState();
    private static final OrderState CANCELLED = new CancelledState();

    private static void assertAllowedOnlyFrom(OrderState allowed, OrderState next, UnaryOperator<OrderState> action) {
        for (OrderState state : List.of(PAID, SHIPPING, COMPLETED, CANCELLED)) {
            if (state.equals(allowed)) {
                assertEquals(next, action.apply(state));
            } else {
                assertEquals(ErrorCode.INVALID_STATUS, assertThrows(ShopException.class, () -> action.apply(state)).code());
            }
        }
    }

    @Test
    @DisplayName("Giao: chỉ từ PAID")
    void ship() {
        assertAllowedOnlyFrom(PAID, SHIPPING, OrderState::ship);
    }

    @Test
    @DisplayName("Hoàn tất: chỉ từ SHIPPING")
    void complete() {
        assertAllowedOnlyFrom(SHIPPING, COMPLETED, OrderState::complete);
    }

    @Test
    @DisplayName("Hủy: chỉ từ PAID")
    void cancel() {
        assertAllowedOnlyFrom(PAID, CANCELLED, OrderState::cancel);
    }

    @Test
    @DisplayName("Đổi tên trong database thành object, tên lạ thì báo lỗi")
    void byName() {
        for (OrderState state : List.of(PAID, SHIPPING, COMPLETED, CANCELLED)) {
            assertEquals(state, OrderStates.byName(state.name()));
        }
        assertThrows(IllegalArgumentException.class, () -> OrderStates.byName("paid"));
    }
}
