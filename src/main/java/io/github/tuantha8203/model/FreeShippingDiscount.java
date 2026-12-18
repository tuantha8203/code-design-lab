package io.github.tuantha8203.model;

import java.util.List;

// Miễn phí ship, giá hàng giữ nguyên
public record FreeShippingDiscount() implements Discount {

    @Override
    public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
        return new PriceBreakdown(before.subtotal(), before.discount(), new Money(0));
    }

    @Override
    public CouponGroup group() {
        return CouponGroup.SHIPPING;
    }
}
