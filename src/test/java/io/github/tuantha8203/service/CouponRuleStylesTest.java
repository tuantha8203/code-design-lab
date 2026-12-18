package io.github.tuantha8203.service;

import io.github.tuantha8203.builder.CouponBuilder;
import io.github.tuantha8203.model.CouponCombination;
import io.github.tuantha8203.model.CouponFacts;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PricingInput;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.model.StandardShipping;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static io.github.tuantha8203.builder.CouponBuilder.aCoupon;
import static io.github.tuantha8203.model.ErrorCode.COUPON_ALREADY_USED;
import static io.github.tuantha8203.model.ErrorCode.COUPON_EXPIRED;
import static io.github.tuantha8203.model.ErrorCode.COUPON_MIN_ORDER_NOT_MET;
import static io.github.tuantha8203.model.ErrorCode.COUPON_USAGE_LIMIT_REACHED;
import static io.github.tuantha8203.model.ErrorCode.INVALID_COUPON;
import static org.junit.jupiter.api.Assertions.assertEquals;

/*
 * Bài tập so sánh của plan P8: bốn luật áp mã viết theo pattern Specification,
 * so với PriceCalculator.checkUsable đang dùng trong code thật.
 */
class CouponRuleStylesTest {

    // Những gì một luật cần để quyết định
    record Context(CouponFacts facts, Money goodsAmount, LocalDate today) {
    }

    // ===== Specification =====
    interface CouponRule {

        // Mọi lý do không thỏa, theo thứ tự các luật. Rỗng nghĩa là dùng được
        List<ErrorCode> violations(Context context);

        default CouponRule and(CouponRule other) {
            return context -> {
                List<ErrorCode> all = new ArrayList<>(violations(context));
                all.addAll(other.violations(context));
                return all;
            };
        }

        static CouponRule rule(ErrorCode error, Predicate<Context> satisfied) {
            return context -> satisfied.test(context) ? List.of() : List.of(error);
        }
    }

    static final CouponRule NOT_EXPIRED = CouponRule.rule(COUPON_EXPIRED,
            context -> !context.today().isAfter(context.facts().coupon().getExpiresOn()));
    static final CouponRule MIN_ORDER_MET = CouponRule.rule(COUPON_MIN_ORDER_NOT_MET,
            context -> !context.goodsAmount().isLessThan(context.facts().coupon().getMinOrder()));
    static final CouponRule FIRST_USE = CouponRule.rule(COUPON_ALREADY_USED,
            context -> context.facts().usedByCustomer() == 0);
    static final CouponRule HAS_REMAINING_USES = CouponRule.rule(COUPON_USAGE_LIMIT_REACHED,
            context -> context.facts().totalUses() < context.facts().coupon().getMaxUses());

    static final CouponRule USABLE = NOT_EXPIRED.and(MIN_ORDER_MET).and(FIRST_USE).and(HAS_REMAINING_USES);

    // ===== Dữ liệu: giỏ 300.000, hôm nay là thứ hai 15/06/2026 =====
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private static final Money GOODS = new Money(300000);
    private static final List<OrderLine> LINES = List.of(new OrderLine("SKU1", new Quantity(2), new Money(150000)));

    private static CouponFacts facts(String code, boolean expired, boolean belowMinOrder, boolean used, boolean noUsesLeft) {
        CouponBuilder coupon = aCoupon().code(code)
                .expiringOn(expired ? TODAY.minusDays(1) : TODAY)
                .minOrder(belowMinOrder ? 300001 : 300000)
                .maxUses(noUsesLeft ? 1 : 100);
        return new CouponFacts(coupon.build(), used ? 1 : 0, 1);
    }

    private static Context context(CouponFacts facts) {
        return new Context(facts, GOODS, TODAY);
    }

    // Lỗi mà code thật báo ra, rỗng nếu mã dùng được
    private static Optional<ErrorCode> errorFromRealCode(CouponFacts facts) {
        try {
            PriceCalculator.price(new PricingInput(LINES, new StandardShipping()), new CouponCombination(List.of(facts)), TODAY);
            return Optional.empty();
        } catch (ShopException e) {
            return Optional.of(e.code());
        }
    }

    @Test
    @DisplayName("Lỗi đầu tiên giống code thật trên cả 16 tổ hợp vi phạm")
    void firstViolationMatchesRealCode() {
        for (int bits = 0; bits < 16; bits++) {
            CouponFacts facts = facts("SALE10", (bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0);
            assertEquals(errorFromRealCode(facts), USABLE.violations(context(facts)).stream().findFirst(), "tổ hợp " + bits);
        }
    }

    @Test
    @DisplayName("Làm thêm được: liệt kê mọi lý do")
    void allViolations() {
        CouponFacts bad = facts("SALE10", true, false, true, true);
        assertEquals(List.of(COUPON_EXPIRED, COUPON_ALREADY_USED, COUPON_USAGE_LIMIT_REACHED), USABLE.violations(context(bad)));
    }

    @Test
    @DisplayName("Làm thêm được: ghép lại theo cách khác, ví dụ lọc mã còn hiệu lực mà không cần biết khách và giỏ hàng")
    void differentCombination() {
        CouponRule stillActive = NOT_EXPIRED.and(HAS_REMAINING_USES);
        assertEquals(List.of(), stillActive.violations(context(facts("SALE10", false, true, true, false))));
    }

    @Test
    @DisplayName("Mã nào áp được cho giỏ này: cả hai cách đều làm được")
    void couponsUsableForThisCart() {
        List<CouponFacts> all = List.of(
                facts("OK1", false, false, false, false),
                facts("HETHAN", true, false, false, false),
                facts("DADUNG", false, false, true, false),
                facts("OK2", false, false, false, false));

        List<String> bySpecification = codes(all, facts -> USABLE.violations(context(facts)).isEmpty());
        List<String> byRealCode = codes(all, facts -> errorFromRealCode(facts).isEmpty());

        assertEquals(List.of("OK1", "OK2"), bySpecification);
        assertEquals(bySpecification, byRealCode);
    }

    @Test
    @DisplayName("Thêm luật thứ năm: không áp mã vào cuối tuần")
    void fifthRule() {
        // Mượn tạm mã lỗi INVALID_COUPON, vì đây chỉ là bài tập
        CouponRule notOnWeekend = CouponRule.rule(INVALID_COUPON, context -> context.today().getDayOfWeek().getValue() < DayOfWeek.SATURDAY.getValue());
        CouponRule withFifthRule = USABLE.and(notOnWeekend);

        CouponFacts facts = new CouponFacts(aCoupon().build(), 0, 0);
        assertEquals(List.of(), withFifthRule.violations(new Context(facts, GOODS, TODAY)));
        assertEquals(List.of(INVALID_COUPON), withFifthRule.violations(new Context(facts, GOODS, TODAY.plusDays(5))));
    }

    private static List<String> codes(List<CouponFacts> all, Predicate<CouponFacts> usable) {
        return all.stream().filter(usable).map(facts -> facts.coupon().getCode().value()).toList();
    }
}
