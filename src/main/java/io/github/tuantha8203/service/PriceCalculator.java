package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponFacts;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.ShopException;

import java.time.LocalDate;
import java.util.List;

// Lõi thuần: nơi duy nhất biết luật áp mã và cách tính tiền.
// Chỉ dùng những gì được truyền vào, không đọc database, không xem đồng hồ
public final class PriceCalculator {

    private static final Money SHIPPING_FEE = new Money(30000);

    private PriceCalculator() {
    }

    // facts có thể null (không dùng mã)
    public static PriceBreakdown price(List<OrderLine> lines, CouponFacts facts, LocalDate today) {
        Money subtotal = subtotalOf(lines);
        if (facts == null) {
            return new PriceBreakdown(subtotal, new Money(0), SHIPPING_FEE);
        }
        checkUsable(facts, subtotal, today);
        return new PriceBreakdown(subtotal, discountOf(facts.coupon(), subtotal), SHIPPING_FEE);
    }

    private static Money subtotalOf(List<OrderLine> lines) {
        Money subtotal = new Money(0);
        for (OrderLine line : lines) {
            subtotal = subtotal.plus(line.unitPrice().times(line.quantity().value()));
        }
        return subtotal;
    }

    private static void checkUsable(CouponFacts facts, Money subtotal, LocalDate today) {
        Coupon coupon = facts.coupon();
        if (today.isAfter(coupon.getExpiresOn())) {
            throw new ShopException(ErrorCode.COUPON_EXPIRED);
        }
        if (subtotal.isLessThan(coupon.getMinOrder())) {
            throw new ShopException(ErrorCode.COUPON_MIN_ORDER_NOT_MET);
        }
        if (facts.usedByCustomer() > 0) {
            throw new ShopException(ErrorCode.COUPON_ALREADY_USED);
        }
        if (facts.totalUses() >= coupon.getMaxUses()) {
            throw new ShopException(ErrorCode.COUPON_USAGE_LIMIT_REACHED);
        }
    }

    private static Money discountOf(Coupon coupon, Money subtotal) {
        if (coupon.getType().equals("PERCENT")) {
            Money discount = subtotal.percent(coupon.getValue());
            // maxDiscount = 0 nghĩa là không giới hạn
            if (coupon.getMaxDiscount().amount() > 0) {
                discount = discount.min(coupon.getMaxDiscount());
            }
            return discount;
        }
        if (coupon.getType().equals("FIXED")) {
            // Không giảm quá tạm tính
            return new Money(coupon.getValue()).min(subtotal);
        }
        return new Money(0);
    }
}
