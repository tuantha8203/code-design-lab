package io.github.tuantha8203.model;

// unitPrice: giá của 1 sản phẩm lúc đặt hàng
public record OrderLine(String sku, Quantity quantity, Money unitPrice) {
}
