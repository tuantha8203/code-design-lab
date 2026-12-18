package io.github.tuantha8203.service;

import io.github.tuantha8203.model.AppliedCoupon;
import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCombination;
import io.github.tuantha8203.model.CouponFacts;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.PricedCart;
import io.github.tuantha8203.model.PricingInput;
import io.github.tuantha8203.model.ShopException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Lõi thuần: nơi duy nhất biết luật áp mã và cách cộng tiền. Mỗi loại mã giảm bao nhiêu thì xem Discount.
// Chỉ dùng những gì được truyền vào, không đọc database, không xem đồng hồ
public final class PriceCalculator {

    private PriceCalculator() {
    }

    // Không mã, một mã hay nhiều mã đều đi chung một đường: kiểm tra, giảm, rồi tới mã kế
    public static PricedCart price(PricingInput input, CouponCombination combination, LocalDate today) {
        PriceBreakdown price = new PriceBreakdown(subtotalOf(input.lines()), new Money(0), input.shippingMethod().fee(input.lines()));
        List<AppliedCoupon> applied = new ArrayList<>();
        for (CouponFacts facts : combination.coupons()) {
            // Đơn tối thiểu so với tiền hàng còn lại sau các mã trước
            checkUsable(facts, price.subtotal().minus(price.discount()), today);
            PriceBreakdown after = facts.coupon().getDiscount().apply(price, input);
            applied.add(new AppliedCoupon(facts.coupon().getCode(), after.discount().minus(price.discount())));
            price = after;
        }
        return new PricedCart(price, applied);
    }

    private static Money subtotalOf(List<OrderLine> lines) {
        Money subtotal = new Money(0);
        for (OrderLine line : lines) {
            subtotal = subtotal.plus(line.unitPrice().times(line.quantity().value()));
        }
        return subtotal;
    }

    private static void checkUsable(CouponFacts facts, Money goodsAmount, LocalDate today) {
        Coupon coupon = facts.coupon();
        if (today.isAfter(coupon.getExpiresOn())) {
            throw new ShopException(ErrorCode.COUPON_EXPIRED);
        }
        if (goodsAmount.isLessThan(coupon.getMinOrder())) {
            throw new ShopException(ErrorCode.COUPON_MIN_ORDER_NOT_MET);
        }
        if (facts.usedByCustomer() > 0) {
            throw new ShopException(ErrorCode.COUPON_ALREADY_USED);
        }
        if (facts.totalUses() >= coupon.getMaxUses()) {
            throw new ShopException(ErrorCode.COUPON_USAGE_LIMIT_REACHED);
        }
    }
}
