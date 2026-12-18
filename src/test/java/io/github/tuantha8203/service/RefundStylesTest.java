package io.github.tuantha8203.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/*
 * Minh họa của plan S3. Các class ở đây là bản rút gọn, code thật chưa có hoàn tiền (CR7).
 *
 * Kịch bản chung: hủy một đơn thì hoàn tiền rồi trả hàng về kho. Cổng CashOnDelivery không hoàn tiền được.
 */
class RefundStylesTest {

    private final List<String> log = new ArrayList<>();

    // ===== Vi phạm Liskov: interface hứa refund, nhưng một cổng không làm được =====
    interface WideGateway {
        void refund(String paymentRef);
    }

    static class WideCashOnDelivery implements WideGateway {
        @Override
        public void refund(String paymentRef) {
            throw new UnsupportedOperationException();
        }
    }

    // Compiler hài lòng, người gọi không có cách nào biết trước là sẽ hỏng
    private void cancelWide(WideGateway gateway) {
        log.add("đơn CANCELLED");
        gateway.refund("PAY-1");
        log.add("trả hàng về kho");
    }

    // ===== Tách interface (S4): chỉ cổng làm được mới hứa =====
    interface Gateway {
        String name();
    }

    interface Refundable {
        void refund(String paymentRef);
    }

    class Card implements Gateway, Refundable {
        @Override
        public String name() {
            return "card";
        }

        @Override
        public void refund(String paymentRef) {
            log.add("hoàn tiền " + paymentRef);
        }
    }

    static class CashOnDelivery implements Gateway {
        @Override
        public String name() {
            return "cod";
        }
    }

    // Nhận Refundable: đưa cổng không hoàn tiền được vào đây thì không biên dịch được
    private void cancel(Refundable gateway) {
        log.add("đơn CANCELLED");
        gateway.refund("PAY-1");
        log.add("trả hàng về kho");
    }

    @Nested
    @DisplayName("Vi phạm: refund ném UnsupportedOperationException")
    class Violation {

        @Test
        @DisplayName("Đơn đã đổi trạng thái nhưng hàng không về kho")
        void orderIsLeftHalfCancelled() {
            assertThrows(UnsupportedOperationException.class, () -> cancelWide(new WideCashOnDelivery()));

            assertEquals(List.of("đơn CANCELLED"), log);
        }
    }

    @Nested
    @DisplayName("Tách Refundable")
    class Split {

        @Test
        @DisplayName("Cổng hoàn tiền được thì chạy hết các bước")
        void refundableGatewayCancelsCompletely() {
            cancel(new Card());
            // cancel(new CashOnDelivery()); // lỗi biên dịch: CashOnDelivery không phải Refundable

            assertEquals(List.of("đơn CANCELLED", "hoàn tiền PAY-1", "trả hàng về kho"), log);
        }
    }
}
