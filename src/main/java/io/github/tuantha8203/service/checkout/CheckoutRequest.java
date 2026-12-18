package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.CartItem;

import java.util.List;

// Những gì đã biết trước khi tính giá
public record CheckoutRequest(String customer, List<CartItem> items) {
}
