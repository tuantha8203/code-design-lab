package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.OrderRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

// Nơi duy nhất biết luật áp mã và cách tính tiền. cart show và checkout cùng gọi vào đây
public class PricingService {

    private static final Money SHIPPING_FEE = new Money(30000);

    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;
    private final Clock clock;

    public PricingService(CouponRepository couponRepository, OrderRepository orderRepository, Clock clock) {
        this.couponRepository = couponRepository;
        this.orderRepository = orderRepository;
        this.clock = clock;
    }

    // couponCode có thể null (không dùng mã)
    public PriceBreakdown price(String customer, List<OrderLine> lines, CouponCode couponCode) {
        Money subtotal = new Money(0);
        for (OrderLine line : lines) {
            subtotal = subtotal.plus(line.unitPrice().times(line.quantity().value()));
        }

        Money discount = new Money(0);
        if (couponCode != null) {
            discount = discountOf(findUsableCoupon(customer, couponCode, subtotal), subtotal);
        }
        return new PriceBreakdown(subtotal, discount, SHIPPING_FEE);
    }

    private Coupon findUsableCoupon(String customer, CouponCode couponCode, Money subtotal) {
        Coupon coupon = couponRepository.findByCode(couponCode);
        if (coupon == null) {
            throw new RuntimeException("COUPON_NOT_FOUND");
        }
        if (LocalDate.now(clock).isAfter(coupon.getExpiresOn())) {
            throw new RuntimeException("COUPON_EXPIRED");
        }
        if (subtotal.isLessThan(coupon.getMinOrder())) {
            throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
        }
        if (orderRepository.countByCustomerAndCoupon(customer, couponCode) > 0) {
            throw new RuntimeException("COUPON_ALREADY_USED");
        }
        if (orderRepository.countByCoupon(couponCode) >= coupon.getMaxUses()) {
            throw new RuntimeException("COUPON_USAGE_LIMIT_REACHED");
        }
        return coupon;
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
