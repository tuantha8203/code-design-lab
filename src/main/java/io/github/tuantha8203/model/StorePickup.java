package io.github.tuantha8203.model;

import java.util.List;

// Nhận tại cửa hàng: không có phí nên không dùng được FREESHIP, để khách khỏi mất mã
public record StorePickup() implements ShippingMethod {

    @Override
    public String name() {
        return "PICKUP";
    }

    @Override
    public Money fee(List<OrderLine> lines) {
        return new Money(0);
    }

    @Override
    public Money feeWithFreeShip(Money fee) {
        throw new ShopException(ErrorCode.COUPON_NOT_APPLICABLE);
    }
}
