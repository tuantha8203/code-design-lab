package io.github.tuantha8203.model;

import java.util.List;

// Giảm theo phần trăm tạm tính. maxDiscount = 0 nghĩa là không giới hạn
public record PercentDiscount(long percent, Money maxDiscount) implements Discount {

    public PercentDiscount {
        if (percent > 100) {
            throw new IllegalArgumentException("Phần trăm giảm không được quá 100: " + percent);
        }
    }

    @Override
    public PriceBreakdown apply(PriceBreakdown before, List<OrderLine> lines) {
        Money discount = before.subtotal().percent(percent);
        if (maxDiscount.amount() > 0) {
            discount = discount.min(maxDiscount);
        }
        return new PriceBreakdown(before.subtotal(), discount, before.shipping());
    }

    @Override
    public CouponGroup group() {
        return CouponGroup.MONEY;
    }
}
