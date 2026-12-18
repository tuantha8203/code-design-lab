package io.github.tuantha8203.model;

import java.util.List;

// Một cách giao hàng: phí bao nhiêu, và mã FREESHIP làm gì với phí đó
public interface ShippingMethod {

    String name();

    Money fee(List<OrderLine> lines);

    // Phí còn lại khi dùng mã FREESHIP. Không cho dùng thì ném ShopException
    Money feeWithFreeShip(Money fee);
}
