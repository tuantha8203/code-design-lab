package io.github.tuantha8203.service;

import io.github.tuantha8203.fake.InMemoryCouponRepository;
import io.github.tuantha8203.fake.InMemoryOrderRepository;
import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Quantity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Unit test cho luật mã và cách tính tiền (CR4). Không cần database, "hôm nay" luôn là 15/06/2026
class PricingServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private static final Clock CLOCK = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
    private static final CouponCode CODE = new CouponCode("MA");

    // 2 x 150.000 = 300.000
    private static final List<OrderLine> TWO_SHIRTS = List.of(new OrderLine("SKU1", new Quantity(2), new Money(150000)));

    private final InMemoryCouponRepository coupons = new InMemoryCouponRepository();
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final PricingService pricing = new PricingService(coupons, orders, CLOCK);

    private void coupon(String type, long value, long maxDiscount, LocalDate expiresOn, long minOrder, int maxUses) {
        coupons.insert(new Coupon(CODE, type, value, new Money(maxDiscount), expiresOn, new Money(minOrder), maxUses));
    }

    private void orderUsingCouponBy(String customer) {
        orders.insert(new Order(0, customer, "PAID", CODE, new Money(300000), new Money(0), new Money(30000), new Money(330000), TODAY, List.of()));
    }

    private long discount() {
        return pricing.price("alice", TWO_SHIRTS, CODE).discount().amount();
    }

    private void assertRejected(String errorCode) {
        assertEquals(errorCode, assertThrows(RuntimeException.class, this::discount).getMessage());
    }

    @Test
    @DisplayName("Không dùng mã")
    void noCoupon() {
        PriceBreakdown price = pricing.price("alice", TWO_SHIRTS, null);

        assertEquals(new PriceBreakdown(new Money(300000), new Money(0), new Money(30000)), price);
        assertEquals(new Money(330000), price.total());
    }

    @Test
    @DisplayName("PERCENT chưa chạm trần")
    void percentCoupon() {
        coupon("PERCENT", 10, 50000, TODAY, 0, 100);
        assertEquals(30000, discount());
    }

    @Test
    @DisplayName("PERCENT chạm trần")
    void percentCouponCapped() {
        coupon("PERCENT", 20, 50000, TODAY, 0, 100);
        assertEquals(50000, discount());
    }

    @Test
    @DisplayName("FIXED không giảm quá tiền hàng")
    void fixedCouponLargerThanSubtotal() {
        coupon("FIXED", 500000, 0, TODAY, 0, 100);
        assertEquals(300000, discount());
    }

    @Test
    @DisplayName("Mã không tồn tại")
    void unknownCoupon() {
        assertRejected("COUPON_NOT_FOUND");
    }

    @Test
    @DisplayName("Mã hết hạn hôm qua")
    void couponExpiredYesterday() {
        coupon("PERCENT", 10, 0, TODAY.minusDays(1), 0, 100);
        assertRejected("COUPON_EXPIRED");
    }

    @Test
    @DisplayName("Mã hết hạn hôm nay vẫn dùng được")
    void couponExpiringTodayIsValid() {
        coupon("PERCENT", 10, 0, TODAY, 0, 100);
        assertEquals(30000, discount());
    }

    @Test
    @DisplayName("Đơn tối thiểu: vừa đủ thì được, thiếu 1 đồng thì không")
    void minOrder() {
        coupon("PERCENT", 10, 0, TODAY, 300000, 100);
        assertEquals(30000, discount());

        coupon("PERCENT", 10, 0, TODAY, 300001, 100);
        assertRejected("COUPON_MIN_ORDER_NOT_MET");
    }

    @Test
    @DisplayName("Khách đã dùng mã thì bị chặn, khách khác dùng thì không sao")
    void alreadyUsed() {
        coupon("PERCENT", 10, 0, TODAY, 0, 100);
        orderUsingCouponBy("bob");
        assertEquals(30000, discount());

        orderUsingCouponBy("alice");
        assertRejected("COUPON_ALREADY_USED");
    }

    @Test
    @DisplayName("Mã hết lượt")
    void usageLimitReached() {
        coupon("PERCENT", 10, 0, TODAY, 0, 1);
        orderUsingCouponBy("bob");
        assertRejected("COUPON_USAGE_LIMIT_REACHED");
    }
}
