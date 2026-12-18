package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.RepositoryException;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryCouponRepository implements CouponRepository {

    private final Map<CouponCode, Coupon> coupons = new HashMap<>();

    @Override
    public void insert(Coupon coupon) {
        if (coupons.putIfAbsent(coupon.getCode(), coupon) != null) {
            throw new RepositoryException(new IllegalStateException("Trùng mã: " + coupon.getCode().value()));
        }
    }

    @Override
    public Optional<Coupon> findByCode(CouponCode code) {
        return Optional.ofNullable(coupons.get(code));
    }
}
