package io.github.tuantha8203.model;

import java.util.List;

// Nơi duy nhất đổi tên trạng thái trong database thành object
public final class OrderStates {

    private static final List<OrderState> ALL = List.of(new PaidState(), new ShippingState(), new CompletedState(), new CancelledState());

    private OrderStates() {
    }

    public static OrderState byName(String name) {
        return ALL.stream()
                .filter(state -> state.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Trạng thái không tồn tại: " + name));
    }
}
