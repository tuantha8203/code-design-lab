package io.github.tuantha8203.service;

import io.github.tuantha8203.builder.CouponBuilder;
import io.github.tuantha8203.model.CouponCombination;
import io.github.tuantha8203.model.CouponFacts;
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

import java.time.LocalDate;
import java.util.List;

import static io.github.tuantha8203.builder.CouponBuilder.aCoupon;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Test cho lõi thuần (F3): chỉ truyền dữ liệu vào và so kết quả, không có class giả nào
class PriceCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    private static List<OrderLine> cart(long price, int quantity) {
        return List.of(new OrderLine("SKU1", new Quantity(quantity), new Money(price)));
    }

    private static CouponFacts unused(CouponBuilder coupon) {
        return new CouponFacts(coupon.build(), 0, 0);
    }

    private static PriceBreakdown price(List<OrderLine> lines, CouponFacts... coupons) {
        return PriceCalculator.price(new PricingInput(lines, new StandardShipping()), new CouponCombination(List.of(coupons)), TODAY).price();
    }

    // Tiền giảm cho giỏ hàng 300.000
    private static long discount(CouponFacts facts) {
        return price(cart(150000, 2), facts).discount().amount();
    }

    private static void assertRejected(ErrorCode expected, CouponFacts facts) {
        assertEquals(expected, assertThrows(ShopException.class, () -> discount(facts)).code());
    }

    // ===== Tính tiền =====

    @Test
    @DisplayName("Không dùng mã: tạm tính cộng phí ship")
    void noCoupon() {
        PriceBreakdown price = price(cart(150000, 2));

        assertEquals(new PriceBreakdown(new Money(300000), new Money(0), new Money(30000)), price);
        assertEquals(new Money(330000), price.total());
    }

    @Test
    @DisplayName("Tạm tính cộng mọi dòng hàng")
    void subtotalSumsAllLines() {
        List<OrderLine> lines = List.of(
                new OrderLine("SKU1", new Quantity(2), new Money(150000)),
                new OrderLine("SKU2", new Quantity(1), new Money(400000)));

        assertEquals(new Money(700000), price(lines).subtotal());
    }

    @Test
    @DisplayName("PERCENT")
    void percent() {
        assertEquals(30000, discount(unused(aCoupon().percent(10))));
    }

    @Test
    @DisplayName("PERCENT làm tròn xuống")
    void percentRoundsDown() {
        PriceBreakdown price = price(cart(99999, 3), unused(aCoupon().percent(10)));
        assertEquals(new Money(29999), price.discount());
    }

    @Test
    @DisplayName("PERCENT chạm trần")
    void percentCapped() {
        assertEquals(50000, discount(unused(aCoupon().percent(20).maxDiscount(50000))));
    }

    @Test
    @DisplayName("Trần 0 nghĩa là không giới hạn")
    void zeroCapMeansNoLimit() {
        assertEquals(60000, discount(unused(aCoupon().percent(20).maxDiscount(0))));
    }

    @Test
    @DisplayName("Giảm 100% thì chỉ còn phí ship")
    void fullPercentLeavesShipping() {
        PriceBreakdown price = price(cart(150000, 2), unused(aCoupon().percent(100)));
        assertEquals(new Money(30000), price.total());
    }

    @Test
    @DisplayName("FIXED nhỏ hơn tạm tính")
    void fixed() {
        assertEquals(50000, discount(unused(aCoupon().fixed(50000))));
    }

    @Test
    @DisplayName("FIXED không giảm quá tạm tính")
    void fixedCappedAtSubtotal() {
        assertEquals(300000, discount(unused(aCoupon().fixed(500000))));
    }

    // ===== Luật áp mã =====

    @Test
    @DisplayName("Hết hạn hôm qua")
    void expiredYesterday() {
        assertRejected(ErrorCode.COUPON_EXPIRED, unused(aCoupon().expiringOn(TODAY.minusDays(1))));
    }

    @Test
    @DisplayName("Hết hạn hôm nay vẫn dùng được")
    void expiringTodayIsValid() {
        assertEquals(30000, discount(unused(aCoupon().percent(10).expiringOn(TODAY))));
    }

    @Test
    @DisplayName("Vừa đủ đơn tối thiểu")
    void minOrderExactlyMet() {
        assertEquals(30000, discount(unused(aCoupon().percent(10).minOrder(300000))));
    }

    @Test
    @DisplayName("Thiếu 1 đồng so với đơn tối thiểu")
    void minOrderMissedByOne() {
        assertRejected(ErrorCode.COUPON_MIN_ORDER_NOT_MET, unused(aCoupon().minOrder(300001)));
    }

    @Test
    @DisplayName("Khách đã dùng mã")
    void alreadyUsedByCustomer() {
        assertRejected(ErrorCode.COUPON_ALREADY_USED, new CouponFacts(aCoupon().build(), 1, 1));
    }

    @Test
    @DisplayName("Chỉ khách khác đã dùng thì vẫn được")
    void usedByOthersIsFine() {
        assertEquals(30000, discount(new CouponFacts(aCoupon().percent(10).maxUses(100).build(), 0, 5)));
    }

    @Test
    @DisplayName("Hết lượt")
    void usageLimitReached() {
        assertRejected(ErrorCode.COUPON_USAGE_LIMIT_REACHED, new CouponFacts(aCoupon().maxUses(5).build(), 0, 5));
    }

    @Test
    @DisplayName("Lượt cuối cùng vẫn dùng được")
    void lastUseIsAllowed() {
        assertEquals(30000, discount(new CouponFacts(aCoupon().percent(10).maxUses(5).build(), 0, 4)));
    }

    // ===== Thứ tự báo lỗi =====

    @Test
    @DisplayName("Hết hạn báo trước đơn tối thiểu")
    void expiredBeforeMinOrder() {
        assertRejected(ErrorCode.COUPON_EXPIRED, unused(aCoupon().expiringOn(TODAY.minusDays(1)).minOrder(300001)));
    }

    @Test
    @DisplayName("Đơn tối thiểu báo trước đã dùng")
    void minOrderBeforeAlreadyUsed() {
        assertRejected(ErrorCode.COUPON_MIN_ORDER_NOT_MET, new CouponFacts(aCoupon().minOrder(300001).build(), 1, 1));
    }

    @Test
    @DisplayName("Đã dùng báo trước hết lượt")
    void alreadyUsedBeforeUsageLimit() {
        assertRejected(ErrorCode.COUPON_ALREADY_USED, new CouponFacts(aCoupon().maxUses(1).build(), 1, 1));
    }
}
