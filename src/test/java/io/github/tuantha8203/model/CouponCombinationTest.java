package io.github.tuantha8203.model;

import io.github.tuantha8203.builder.CouponBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.tuantha8203.builder.CouponBuilder.aCoupon;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Luật dùng chung nhiều mã (CR3)
class CouponCombinationTest {

    private static final CouponFacts SALE10 = facts(aCoupon().percent(10));
    private static final CouponFacts GIAM50K = facts(aCoupon().code("GIAM50K").fixed(50000));
    private static final CouponFacts SHIP0 = facts(aCoupon().code("SHIP0").freeShip());

    private static CouponFacts facts(CouponBuilder coupon) {
        return new CouponFacts(coupon.build(), 0, 0);
    }

    private static void assertNotAllowed(CouponFacts... coupons) {
        ShopException error = assertThrows(ShopException.class, () -> new CouponCombination(List.of(coupons)));
        assertEquals(ErrorCode.COUPON_COMBINATION_NOT_ALLOWED, error.code());
    }

    @Test
    @DisplayName("Không mã và một mã đều hợp lệ")
    void zeroOrOneCoupon() {
        assertEquals(List.of(), new CouponCombination(List.of()).coupons());
        assertEquals(List.of(SHIP0), new CouponCombination(List.of(SHIP0)).coupons());
    }

    @Test
    @DisplayName("Mã giảm tiền luôn đứng trước mã ship")
    void moneyComesFirst() {
        assertEquals(List.of(SALE10, SHIP0), new CouponCombination(List.of(SHIP0, SALE10)).coupons());
    }

    @Test
    @DisplayName("Cùng nhóm, trùng mã, hoặc ba mã thì bị từ chối")
    void notAllowed() {
        assertNotAllowed(SALE10, GIAM50K);
        assertNotAllowed(SHIP0, SHIP0);
        assertNotAllowed(SALE10, SHIP0, GIAM50K);
    }
}
