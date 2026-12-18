package io.github.tuantha8203.model;

public record CouponCode(String value) {

    public CouponCode {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Mã giảm giá không được rỗng");
        }
    }
}
