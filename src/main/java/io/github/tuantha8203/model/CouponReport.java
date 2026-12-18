package io.github.tuantha8203.model;

// Một mã đã được dùng bao nhiêu lượt và giảm tổng cộng bao nhiêu, không tính đơn đã hủy
public record CouponReport(CouponCode code, long uses, Money discount) {
}
