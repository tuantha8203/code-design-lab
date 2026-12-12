package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.repository.CouponRepository;

import java.time.LocalDate;

public class CouponService {

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public void addCoupon(String code, String type, long value, long maxDiscount,
                          LocalDate expiresOn, long minOrder, int maxUses) {
        couponRepository.insert(new Coupon(code, type, value, maxDiscount, expiresOn, minOrder, maxUses));
    }
}
