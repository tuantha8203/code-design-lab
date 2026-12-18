package io.github.tuantha8203.service;

import io.github.tuantha8203.builder.CouponBuilder;
import io.github.tuantha8203.model.CouponCombination;
import io.github.tuantha8203.model.CouponFacts;
import io.github.tuantha8203.model.CouponGroup;
import io.github.tuantha8203.model.Discount;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.FreeShippingDiscount;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PercentDiscount;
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

// Bài tập của plan P4: pattern Composite, và chỗ nó không vừa với CR3
class CompositeDiscountTest {

    // Một nhóm mã cũng là một mã
    record CombinedDiscount(List<Discount> parts) implements Discount {

        @Override
        public PriceBreakdown apply(PriceBreakdown before, PricingInput input) {
            PriceBreakdown price = before;
            for (Discount part : parts) {
                price = part.apply(price, input);
            }
            return price;
        }

        // Dấu hiệu đầu tiên của việc không vừa: nhóm gồm cả mã tiền lẫn mã ship thì thuộc nhóm nào?
        @Override
        public CouponGroup group() {
            throw new UnsupportedOperationException();
        }
    }

    private static final PricingInput CART = new PricingInput(
            List.of(new OrderLine("SKU1", new Quantity(2), new Money(150000))), new StandardShipping());
    private static final PriceBreakdown BEFORE = new PriceBreakdown(new Money(300000), new Money(0), new Money(30000));
    private static final Discount SALE10 = new PercentDiscount(10, new Money(0));
    private static final Discount FREE_SHIP = new FreeShippingDiscount();

    @Test
    @DisplayName("Người gọi dùng một mã hay một nhóm mã đều như nhau")
    void groupIsUsedLikeASingleDiscount() {
        Discount combined = new CombinedDiscount(List.of(SALE10, FREE_SHIP));

        assertEquals(new Money(300000), SALE10.apply(BEFORE, CART).total());
        assertEquals(new Money(270000), combined.apply(BEFORE, CART).total());
    }

    @Test
    @DisplayName("Nhóm rỗng không giảm gì, nhóm lồng trong nhóm vẫn chạy")
    void emptyAndNestedGroups() {
        Discount empty = new CombinedDiscount(List.of());
        Discount nested = new CombinedDiscount(List.of(SALE10, new CombinedDiscount(List.of(FREE_SHIP, empty))));

        assertEquals(BEFORE, empty.apply(BEFORE, CART));
        assertEquals(new Money(270000), nested.apply(BEFORE, CART).total());
    }

    @Test
    @DisplayName("Chỗ vướng: không kiểm tra được đơn tối thiểu của mã ship sau khi đã giảm tiền")
    void cannotCheckRulesBetweenParts() {
        // Composite áp một mạch, vẫn miễn ship dù chỉ còn 270.000
        assertEquals(new Money(0), new CombinedDiscount(List.of(SALE10, FREE_SHIP)).apply(BEFORE, CART).shipping());

        // PriceCalculator kiểm tra xen giữa hai lần giảm, nên từ chối đúng như CR3 yêu cầu
        CouponCombination combination = new CouponCombination(List.of(
                unused(aCoupon().percent(10)),
                unused(aCoupon().code("SHIP300").freeShip().minOrder(300000))));
        ShopException error = assertThrows(ShopException.class, () -> PriceCalculator.price(CART, combination, LocalDate.of(2026, 6, 15)));
        assertEquals(ErrorCode.COUPON_MIN_ORDER_NOT_MET, error.code());
    }

    private static CouponFacts unused(CouponBuilder coupon) {
        return new CouponFacts(coupon.build(), 0, 0);
    }
}
