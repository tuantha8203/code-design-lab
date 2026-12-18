package io.github.tuantha8203.model;

// Đang giao, không hủy được nữa
public record ShippingState() implements OrderState {

    @Override
    public String name() {
        return "SHIPPING";
    }

    @Override
    public OrderState complete() {
        return new CompletedState();
    }
}
