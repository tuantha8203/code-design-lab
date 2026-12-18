package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.Money;

// Những gì đã biết sau khi tính giá
public record PricedCheckout(String customer, Money total) {
}
