package io.github.tuantha8203.model;

// Giảm một số tiền cố định, không quá tạm tính
public record FixedDiscount(Money amount) implements Discount {

    @Override
    public PriceBreakdown apply(PriceBreakdown before, PricingInput input) {
        return new PriceBreakdown(before.subtotal(), amount.min(before.subtotal()), before.shipping());
    }

    @Override
    public CouponGroup group() {
        return CouponGroup.MONEY;
    }
}
