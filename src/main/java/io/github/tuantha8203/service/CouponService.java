package io.github.tuantha8203.service;

import io.github.tuantha8203.repository.CouponRepository;

public class CouponService {

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }
}
