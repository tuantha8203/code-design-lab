package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.repository.CouponRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryCouponRepository implements CouponRepository {

    private final Map<CouponCode, Coupon> coupons = new HashMap<>();

    @Override
    public void insert(Coupon coupon) {
        coupons.put(coupon.getCode(), coupon);
    }

    @Override
    public Optional<Coupon> findByCode(CouponCode code) {
        return Optional.ofNullable(coupons.get(code));
    }
}
