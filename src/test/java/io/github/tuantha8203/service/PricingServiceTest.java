package io.github.tuantha8203.service;

import io.github.tuantha8203.fake.InMemoryCouponRepository;
import io.github.tuantha8203.fake.InMemoryOrderRepository;
import io.github.tuantha8203.model.AppliedCoupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.PricingInput;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.model.StandardShipping;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static io.github.tuantha8203.builder.CouponBuilder.aCoupon;
import static io.github.tuantha8203.builder.OrderBuilder.anOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Unit test cho luật mã và cách tính tiền (CR4). Không cần database, "hôm nay" luôn là 15/06/2026
class PricingServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private static final Clock CLOCK = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
    private static final CouponCode SALE10 = new CouponCode("SALE10");

    // 2 x 150.000 = 300.000
    private static final PricingInput TWO_SHIRTS = new PricingInput(
            List.of(new OrderLine("SKU1", new Quantity(2), new Money(150000))), new StandardShipping());

    private final InMemoryCouponRepository coupons = new InMemoryCouponRepository();
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final PricingService pricing = new PricingService(coupons, orders, CLOCK);

    private long discount() {
        return pricing.price("alice", TWO_SHIRTS, List.of(SALE10)).price().discount().amount();
    }

    private void saveOrderUsingSale10(String customer) {
        long id = orders.insert(anOrder().by(customer).build());
        orders.insertCoupon(id, new AppliedCoupon(SALE10, new Money(15000)));
    }

    private void assertRejected(ErrorCode expected) {
        assertEquals(expected, assertThrows(ShopException.class, this::discount).code());
    }

    @Test
    @DisplayName("Không dùng mã")
    void noCoupon() {
        PriceBreakdown price = pricing.price("alice", TWO_SHIRTS, List.of()).price();

        assertEquals(new PriceBreakdown(new Money(300000), new Money(0), new Money(30000)), price);
        assertEquals(new Money(330000), price.total());
    }

    @Test
    @DisplayName("PERCENT chưa chạm trần")
    void percentCoupon() {
        coupons.insert(aCoupon().percent(10).maxDiscount(50000).build());
        assertEquals(30000, discount());
    }

    @Test
    @DisplayName("PERCENT chạm trần")
    void percentCouponCapped() {
        coupons.insert(aCoupon().percent(20).maxDiscount(50000).build());
        assertEquals(50000, discount());
    }

    @Test
    @DisplayName("FIXED không giảm quá tiền hàng")
    void fixedCouponLargerThanSubtotal() {
        coupons.insert(aCoupon().fixed(500000).build());
        assertEquals(300000, discount());
    }

    @Test
    @DisplayName("Mã không tồn tại")
    void unknownCoupon() {
        assertRejected(ErrorCode.COUPON_NOT_FOUND);
    }

    @Test
    @DisplayName("Mã hết hạn hôm qua")
    void couponExpiredYesterday() {
        coupons.insert(aCoupon().expiringOn(TODAY.minusDays(1)).build());
        assertRejected(ErrorCode.COUPON_EXPIRED);
    }

    @Test
    @DisplayName("Mã hết hạn hôm nay vẫn dùng được")
    void couponExpiringTodayIsValid() {
        coupons.insert(aCoupon().percent(10).expiringOn(TODAY).build());
        assertEquals(30000, discount());
    }

    @Test
    @DisplayName("Đơn tối thiểu: vừa đủ thì được")
    void minOrderExactlyMet() {
        coupons.insert(aCoupon().percent(10).minOrder(300000).build());
        assertEquals(30000, discount());
    }

    @Test
    @DisplayName("Đơn tối thiểu: thiếu 1 đồng thì không")
    void minOrderMissedByOne() {
        coupons.insert(aCoupon().percent(10).minOrder(300001).build());
        assertRejected(ErrorCode.COUPON_MIN_ORDER_NOT_MET);
    }

    @Test
    @DisplayName("Khách đã dùng mã thì bị chặn, khách khác dùng thì không sao")
    void alreadyUsed() {
        coupons.insert(aCoupon().percent(10).build());
        saveOrderUsingSale10("bob");
        assertEquals(30000, discount());

        saveOrderUsingSale10("alice");
        assertRejected(ErrorCode.COUPON_ALREADY_USED);
    }

    @Test
    @DisplayName("Mã hết lượt")
    void usageLimitReached() {
        coupons.insert(aCoupon().maxUses(1).build());
        saveOrderUsingSale10("bob");
        assertRejected(ErrorCode.COUPON_USAGE_LIMIT_REACHED);
    }
}
