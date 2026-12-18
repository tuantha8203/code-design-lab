package io.github.tuantha8203.fake;

import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.CouponRepositoryContract;

class InMemoryCouponRepositoryTest extends CouponRepositoryContract {

    @Override
    protected CouponRepository emptyRepository() {
        return new InMemoryCouponRepository();
    }
}
