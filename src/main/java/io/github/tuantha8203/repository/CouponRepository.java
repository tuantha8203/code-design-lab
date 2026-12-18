package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;

import java.util.Optional;

// Mọi bản cài đặt phải qua được CouponRepositoryContract
public interface CouponRepository {

    // Mã đã tồn tại thì ném RepositoryException và giữ nguyên mã cũ
    void insert(Coupon coupon);

    Optional<Coupon> findByCode(CouponCode code);
}
