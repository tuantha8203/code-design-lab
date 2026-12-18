package io.github.tuantha8203.model;

import java.util.List;

// Với từng sản phẩm, cứ 3 cái thì 1 cái miễn phí
public record BuyTwoGetOneDiscount() implements Discount {

    @Override
    public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
        Money discount = new Money(0);
        for (OrderLine line : lines) {
            discount = discount.plus(line.unitPrice().times(line.quantity().value() / 3));
        }
        return new PriceBreakdown(before.subtotal(), discount, before.shipping());
    }

    @Override
    public CouponGroup group() {
        return CouponGroup.MONEY;
    }
}
