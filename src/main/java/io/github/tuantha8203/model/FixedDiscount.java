package io.github.tuantha8203.model;

import java.util.List;

// Giảm một số tiền cố định, không quá tạm tính
public record FixedDiscount(Money amount) implements Discount {

    @Override
    public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
        return new PriceBreakdown(before.subtotal(), amount.min(before.subtotal()), before.shipping());
    }

    @Override
    public CouponGroup group() {
        return CouponGroup.MONEY;
    }
}
