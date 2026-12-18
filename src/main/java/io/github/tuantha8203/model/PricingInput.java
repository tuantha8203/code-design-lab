package io.github.tuantha8203.model;

import java.util.List;

// Những gì cần biết về giỏ hàng để tính giá
public record PricingInput(List<OrderLine> lines, ShippingMethod shippingMethod) {
}
