package io.github.tuantha8203.model;

// Miễn phí ship, giá hàng giữ nguyên. Miễn được bao nhiêu thì tùy cách giao
public record FreeShippingDiscount() implements Discount {

    @Override
    public PriceBreakdown apply(PriceBreakdown before, PricingInput input) {
        return new PriceBreakdown(before.subtotal(), before.discount(), input.shippingMethod().feeWithFreeShip(before.shipping()));
    }

    @Override
    public CouponGroup group() {
        return CouponGroup.SHIPPING;
    }
}
