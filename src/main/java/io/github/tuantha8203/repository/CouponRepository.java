package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;

public interface CouponRepository {

    void insert(Coupon coupon);

    Coupon findByCode(CouponCode code);
}
