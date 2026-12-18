package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;

import java.util.Optional;

public interface CouponRepository {

    void insert(Coupon coupon);

    Optional<Coupon> findByCode(CouponCode code);
}
