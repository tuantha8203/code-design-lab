package io.github.tuantha8203.model;

// Một mã đã áp vào đơn, và số tiền hàng nó giảm được. Mã ship ghi 0
public record AppliedCoupon(CouponCode code, Money discount) {
}
