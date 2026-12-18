package io.github.tuantha8203.model;

// Doanh thu của một ngày, không tính đơn đã hủy
public record Revenue(long orders, Money total) {
}
