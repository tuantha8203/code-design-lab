package io.github.tuantha8203.model;

// Đã giao xong. Trạng thái cuối
public record CompletedState() implements OrderState {

    @Override
    public String name() {
        return "COMPLETED";
    }
}
