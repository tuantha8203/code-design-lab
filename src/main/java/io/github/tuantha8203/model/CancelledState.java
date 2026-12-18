package io.github.tuantha8203.model;

// Đã hủy và hoàn tiền. Trạng thái cuối
public record CancelledState() implements OrderState {

    @Override
    public String name() {
        return "CANCELLED";
    }
}
