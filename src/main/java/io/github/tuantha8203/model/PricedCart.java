package io.github.tuantha8203.model;

import java.util.List;

// Kết quả tính giá: tổng tiền, và từng mã đã góp phần giảm bao nhiêu
public record PricedCart(PriceBreakdown price, List<AppliedCoupon> coupons) {

    public PricedCart {
        coupons = List.copyOf(coupons);
    }
}
