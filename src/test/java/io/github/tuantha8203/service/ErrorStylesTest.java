package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CouponFacts;
import io.github.tuantha8203.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static io.github.tuantha8203.builder.CouponBuilder.aCoupon;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/*
 * Bài tập so sánh của plan F4. Cùng một luồng checkout rút gọn, viết theo hai cách báo lỗi.
 * Mỗi cách có 3 lớp, giống code thật:
 *   lõi    discount   kiểm tra luật mã, tính tiền giảm
 *   giữa   checkout   tính tiền giảm, rồi thanh toán
 *   rìa    handle     đổi kết quả thành chuỗi cho khách
 */
class ErrorStylesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private static final Money SUBTOTAL = new Money(300000);

    private static final CouponFacts VALID = new CouponFacts(aCoupon().percent(10).build(), 0, 0);
    private static final CouponFacts EXPIRED = new CouponFacts(aCoupon().expiringOn(TODAY.minusDays(1)).build(), 0, 0);
    private static final CouponFacts USED = new CouponFacts(aCoupon().build(), 1, 1);

    enum ShopError {COUPON_EXPIRED, COUPON_ALREADY_USED, PAYMENT_FAILED}

    // ===== Cách 1: exception có kiểu riêng =====
    static class WithException {

        static class ShopException extends RuntimeException {
            final ShopError error;

            ShopException(ShopError error) {
                super(error.name());
                this.error = error;
            }
        }

        static Money discount(CouponFacts facts) {
            if (TODAY.isAfter(facts.coupon().getExpiresOn())) {
                throw new ShopException(ShopError.COUPON_EXPIRED);
            }
            if (facts.usedByCustomer() > 0) {
                throw new ShopException(ShopError.COUPON_ALREADY_USED);
            }
            return SUBTOTAL.percent(facts.coupon().getValue());
        }

        // Lớp giữa không phải viết gì về lỗi: exception tự bay qua
        static Money checkout(CouponFacts facts, boolean paymentOk) {
            Money total = SUBTOTAL.minus(discount(facts));
            if (!paymentOk) {
                throw new ShopException(ShopError.PAYMENT_FAILED);
            }
            return total;
        }

        static String handle(CouponFacts facts, boolean paymentOk) {
            try {
                return "OK total=" + checkout(facts, paymentOk).amount();
            } catch (ShopException e) {
                return "ERROR " + e.error;
            }
        }

        // Quên try/catch: vẫn biên dịch được
        static String handleForgettingErrors(CouponFacts facts) {
            return "OK total=" + checkout(facts, true).amount();
        }
    }

    // ===== Cách 2: Result, lỗi là một giá trị trả về =====
    static class WithResult {

        sealed interface Result<T> {
        }

        record Ok<T>(T value) implements Result<T> {
        }

        record Err<T>(ShopError error) implements Result<T> {
        }

        static Result<Money> discount(CouponFacts facts) {
            if (TODAY.isAfter(facts.coupon().getExpiresOn())) {
                return new Err<>(ShopError.COUPON_EXPIRED);
            }
            if (facts.usedByCustomer() > 0) {
                return new Err<>(ShopError.COUPON_ALREADY_USED);
            }
            return new Ok<>(SUBTOTAL.percent(facts.coupon().getValue()));
        }

        // Lớp giữa phải tự mở ra và chuyển tiếp lỗi
        static Result<Money> checkout(CouponFacts facts, boolean paymentOk) {
            return switch (discount(facts)) {
                case Err<Money>(ShopError error) -> new Err<>(error);
                case Ok<Money>(Money discount) -> paymentOk
                        ? new Ok<>(SUBTOTAL.minus(discount))
                        : new Err<>(ShopError.PAYMENT_FAILED);
            };
        }

        // Bỏ nhánh Err là không biên dịch được
        static String handle(CouponFacts facts, boolean paymentOk) {
            return switch (checkout(facts, paymentOk)) {
                case Ok<Money>(Money total) -> "OK total=" + total.amount();
                case Err<Money>(ShopError error) -> "ERROR " + error;
            };
        }

        // Kẽ hở: không cần giá trị trả về thì vẫn bỏ qua lỗi được, compiler im lặng
        static String handleIgnoringResult(CouponFacts facts) {
            checkout(facts, true);
            return "OK";
        }
    }

    @Nested
    @DisplayName("Hai cách cho cùng kết quả")
    class SameBehavior {

        private void assertBoth(String expected, CouponFacts facts, boolean paymentOk) {
            assertEquals(expected, WithException.handle(facts, paymentOk));
            assertEquals(expected, WithResult.handle(facts, paymentOk));
        }

        @Test
        void success() {
            assertBoth("OK total=270000", VALID, true);
        }

        @Test
        void couponErrors() {
            assertBoth("ERROR COUPON_EXPIRED", EXPIRED, true);
            assertBoth("ERROR COUPON_ALREADY_USED", USED, true);
        }

        @Test
        void paymentError() {
            assertBoth("ERROR PAYMENT_FAILED", VALID, false);
        }
    }

    @Nested
    @DisplayName("Khi người gọi quên xử lý lỗi")
    class ForgettingErrors {

        @Test
        @DisplayName("Exception: biên dịch được, lúc chạy mới nổ")
        void exceptionEscapes() {
            assertThrows(WithException.ShopException.class, () -> WithException.handleForgettingErrors(EXPIRED));
        }

        @Test
        @DisplayName("Result: bỏ qua giá trị trả về thì lỗi biến mất, khách tưởng thành công")
        void ignoredResultIsSilent() {
            assertEquals("OK", WithResult.handleIgnoringResult(EXPIRED));
        }
    }
}
