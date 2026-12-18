package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.checkout.CartNotEmptyRule;
import io.github.tuantha8203.service.checkout.CheckoutRequest;
import io.github.tuantha8203.service.checkout.CheckoutRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/*
 * Bài tập so sánh của plan F5: khi nào một hàm là đủ, khi nào đáng thành class.
 * Các class trong file này là bản rút gọn, trừ CheckoutRule và CartNotEmptyRule ở bài 3 là code thật.
 */
class FunctionOrObjectTest {

    // =====================================================================================
    // Bài 1. Phí ship: ba hàm đi cùng nhau. Yêu cầu mới: phí nhanh theo khu vực, đọc từ bảng
    // =====================================================================================

    record Parcel(int quantity, String region) {
    }

    private static final Parcel TO_HANOI = new Parcel(2, "HN");
    private static final Parcel TO_CA_MAU = new Parcel(2, "CM");
    private static final Map<String, Money> EXPRESS_BASE_FEES = Map.of("HN", new Money(40000), "CM", new Money(70000));

    // ----- OOP: mỗi cách giao một class. Bảng phí là cấu hình nằm trong object -----
    interface Shipping {
        Money fee(Parcel parcel);

        Money feeWithFreeShip(Money fee);
    }

    record Standard() implements Shipping {
        @Override
        public Money fee(Parcel parcel) {
            return new Money(30000);
        }

        @Override
        public Money feeWithFreeShip(Money fee) {
            return new Money(0);
        }
    }

    record Express(Map<String, Money> baseFees) implements Shipping {
        @Override
        public Money fee(Parcel parcel) {
            return baseFees.get(parcel.region()).plus(new Money(5000).times(parcel.quantity()));
        }

        @Override
        public Money feeWithFreeShip(Money fee) {
            return fee.minus(new Money(30000));
        }
    }

    // ----- FP: mỗi việc một Map từ tên sang hàm. Bảng phí được hàm "nhớ" lại (closure) -----
    private static Function<Parcel, Money> expressFee(Map<String, Money> baseFees) {
        return parcel -> baseFees.get(parcel.region()).plus(new Money(5000).times(parcel.quantity()));
    }

    private static Map<String, Function<Parcel, Money>> fees() {
        return new HashMap<>(Map.of(
                "STANDARD", parcel -> new Money(30000),
                "EXPRESS", expressFee(EXPRESS_BASE_FEES)));
    }

    private static Map<String, UnaryOperator<Money>> freeShip() {
        return new HashMap<>(Map.of(
                "STANDARD", fee -> new Money(0),
                "EXPRESS", fee -> fee.minus(new Money(30000))));
    }

    @Nested
    @DisplayName("Bài 1: phí ship")
    class ShippingFees {

        @Test
        @DisplayName("Hai cách cho cùng kết quả, và thêm bảng phí theo khu vực đều gọn")
        void bothHandleRegions() {
            Shipping express = new Express(EXPRESS_BASE_FEES);
            assertEquals(new Money(50000), express.fee(TO_HANOI));
            assertEquals(new Money(80000), express.fee(TO_CA_MAU));
            assertEquals(new Money(20000), express.feeWithFreeShip(express.fee(TO_HANOI)));

            Function<Parcel, Money> fee = fees().get("EXPRESS");
            assertEquals(new Money(50000), fee.apply(TO_HANOI));
            assertEquals(new Money(80000), fee.apply(TO_CA_MAU));
            assertEquals(new Money(20000), freeShip().get("EXPRESS").apply(fee.apply(TO_HANOI)));
        }

        @Test
        @DisplayName("OOP: hai object cùng bảng phí thì bằng nhau và in ra đọc được")
        void objectsCanBeInspected() {
            assertEquals(new Express(EXPRESS_BASE_FEES), new Express(EXPRESS_BASE_FEES));
            assertEquals("Standard[]", new Standard().toString());
        }

        @Test
        @DisplayName("FP: hai hàm cùng bảng phí vẫn khác nhau")
        void functionsCannotBeCompared() {
            assertFalse(expressFee(EXPRESS_BASE_FEES).equals(expressFee(EXPRESS_BASE_FEES)));
        }

        @Test
        @DisplayName("Bẫy FP: thêm cách giao vào một Map mà quên Map kia thì vẫn biên dịch, lúc chạy mới hỏng")
        void forgettingOneMapFailsAtRuntime() {
            Map<String, Function<Parcel, Money>> fees = fees();
            fees.put("ECONOMY", parcel -> new Money(15000));
            // Bên OOP, class Economy thiếu feeWithFreeShip thì không biên dịch được

            assertEquals(new Money(15000), fees.get("ECONOMY").apply(TO_HANOI));
            assertThrows(NullPointerException.class, () -> freeShip().get("ECONOMY").apply(new Money(15000)));
        }
    }

    // =====================================================================================
    // Bài 2. Thử lại. Yêu cầu mới: SMS cũng cần thử lại, nhưng có kiểu kết quả khác
    // =====================================================================================

    interface Payment {
        PaymentResult charge(String paymentRef);
    }

    enum SmsResult {SENT, BUSY}

    interface Sms {
        SmsResult send(String message);
    }

    // ----- OOP: mỗi interface một lớp bọc, vòng lặp bị chép lại -----
    record RetryingPayment(Payment inner) implements Payment {
        @Override
        public PaymentResult charge(String paymentRef) {
            PaymentResult result = inner.charge(paymentRef);
            for (int attempt = 2; attempt <= 3 && result == PaymentResult.DOWN; attempt++) {
                result = inner.charge(paymentRef);
            }
            return result;
        }
    }

    record RetryingSms(Sms inner) implements Sms {
        @Override
        public SmsResult send(String message) {
            SmsResult result = inner.send(message);
            for (int attempt = 2; attempt <= 3 && result == SmsResult.BUSY; attempt++) {
                result = inner.send(message);
            }
            return result;
        }
    }

    // ----- FP: vòng lặp viết một lần, không biết mình đang thử lại việc gì -----
    static <R> R retry(int maxAttempts, Predicate<R> shouldRetry, Supplier<R> call) {
        R result = call.get();
        for (int attempt = 2; attempt <= maxAttempts && shouldRetry.test(result); attempt++) {
            result = call.get();
        }
        return result;
    }

    @Nested
    @DisplayName("Bài 2: thử lại")
    class Retry {

        private final Deque<PaymentResult> payments = new ArrayDeque<>(List.of(PaymentResult.DOWN, PaymentResult.DOWN, PaymentResult.OK));
        private final Deque<SmsResult> messages = new ArrayDeque<>(List.of(SmsResult.BUSY, SmsResult.SENT));
        private final Payment payment = ref -> payments.pop();
        private final Sms sms = message -> messages.pop();

        @Test
        @DisplayName("OOP: hai lớp bọc, hai vòng lặp")
        void twoDecorators() {
            assertEquals(PaymentResult.OK, new RetryingPayment(payment).charge("PAY-1"));
            assertEquals(SmsResult.SENT, new RetryingSms(sms).send("Xin chào"));
        }

        @Test
        @DisplayName("FP: một hàm dùng cho cả hai")
        void oneFunction() {
            assertEquals(PaymentResult.OK, retry(3, result -> result == PaymentResult.DOWN, () -> payment.charge("PAY-1")));
            assertEquals(SmsResult.SENT, retry(3, result -> result == SmsResult.BUSY, () -> sms.send("Xin chào")));
        }

        @Test
        @DisplayName("Kết hợp: lớp bọc giữ interface, hàm giữ vòng lặp. Người gọi vẫn không biết có thử lại")
        void decoratorUsingTheFunction() {
            Payment retryingPayment = ref -> retry(3, result -> result == PaymentResult.DOWN, () -> payment.charge(ref));
            Sms retryingSms = message -> retry(3, result -> result == SmsResult.BUSY, () -> sms.send(message));

            assertEquals(PaymentResult.OK, retryingPayment.charge("PAY-1"));
            assertEquals(SmsResult.SENT, retryingSms.send("Xin chào"));
        }
    }

    // =====================================================================================
    // Bài 3. Luật đặt hàng: CheckoutRule có đúng một hàm, nên nhận được cả class lẫn lambda
    // =====================================================================================

    private static final CheckoutRule<CheckoutRequest> CART_NOT_EMPTY = request -> {
        if (request.items().isEmpty()) {
            throw new ShopException(ErrorCode.CART_EMPTY);
        }
    };

    @Nested
    @DisplayName("Bài 3: luật đặt hàng")
    class Rules {

        @Test
        @DisplayName("Class và lambda chặn giống hệt nhau, dùng chung được trong một danh sách")
        void classAndLambdaBehaveTheSame() {
            CheckoutRequest emptyCart = new CheckoutRequest("alice", List.of());

            for (CheckoutRule<CheckoutRequest> rule : List.of(new CartNotEmptyRule(), CART_NOT_EMPTY)) {
                assertEquals(ErrorCode.CART_EMPTY, assertThrows(ShopException.class, () -> rule.check(emptyCart)).code());
            }
        }

        @Test
        @DisplayName("Class có tên để tìm và để in ra, lambda thì không")
        void onlyTheClassHasAName() {
            assertEquals("CartNotEmptyRule", new CartNotEmptyRule().getClass().getSimpleName());
            assertFalse(CART_NOT_EMPTY.getClass().getSimpleName().contains("CartNotEmpty"));
        }
    }
}
