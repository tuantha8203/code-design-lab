package io.github.tuantha8203.model;

// Đã trả tiền, chưa giao
public record PaidState() implements OrderState {

    @Override
    public String name() {
        return "PAID";
    }

    @Override
    public OrderState ship() {
        return new ShippingState();
    }

    @Override
    public OrderState cancel() {
        return new CancelledState();
    }
}
