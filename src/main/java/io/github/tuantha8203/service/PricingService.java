package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.CouponCombination;
import io.github.tuantha8203.model.CouponFacts;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PricedCart;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.CouponUsage;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Vỏ: lấy dữ liệu rồi đưa cho PriceCalculator tính. cart show và checkout cùng gọi vào đây
public class PricingService {

    private final CouponRepository couponRepository;
    private final CouponUsage couponUsage;
    private final Clock clock;

    public PricingService(CouponRepository couponRepository, CouponUsage couponUsage, Clock clock) {
        this.couponRepository = couponRepository;
        this.couponUsage = couponUsage;
        this.clock = clock;
    }

    // couponCodes rỗng nghĩa là không dùng mã
    public PricedCart price(String customer, List<OrderLine> lines, List<CouponCode> couponCodes) {
        List<CouponFacts> facts = new ArrayList<>();
        for (CouponCode couponCode : couponCodes) {
            facts.add(loadFacts(customer, couponCode));
        }
        return PriceCalculator.price(lines, new CouponCombination(facts), LocalDate.now(clock));
    }

    private CouponFacts loadFacts(String customer, CouponCode couponCode) {
        Coupon coupon = couponRepository.findByCode(couponCode)
                .orElseThrow(() -> new ShopException(ErrorCode.COUPON_NOT_FOUND));
        return new CouponFacts(coupon, couponUsage.countByCustomerAndCoupon(customer, couponCode), couponUsage.countByCoupon(couponCode));
    }
}
