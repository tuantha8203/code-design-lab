package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Lời hứa của Refundable, chạy cho mọi bản cài đặt
public abstract class RefundableContract {

    // Cổng lần nào cũng trả lời như vậy
    protected abstract Refundable refundable(PaymentResult answer);

    @Test
    @DisplayName("Báo đúng kết quả: OK, DECLINED, DOWN. Không ném lỗi")
    void reportsEveryResult() {
        for (PaymentResult result : PaymentResult.values()) {
            assertEquals(result, refundable(result).refund("REFUND-1", new Money(330000)));
        }
    }
}
