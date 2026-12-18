package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/*
 * Lời hứa của PaymentGateway, chạy cho mọi cổng (S3). Thêm cổng mới thì thêm một class kế thừa class này.
 * Không thử số tiền 0đ: hợp đồng không hứa gì về nó, nên mỗi cổng được quyền làm khác nhau.
 */
public abstract class PaymentGatewayContract {

    // Cổng lần nào cũng trả lời như vậy
    protected abstract PaymentGateway gateway(PaymentResult answer);

    // Dùng cho các cổng lấy kết quả từ PaymentSimulator
    protected static PaymentSimulator simulator(PaymentResult answer) {
        return new PaymentSimulator() {
            @Override
            public PaymentResult nextResult() {
                return answer;
            }
        };
    }

    @Test
    @DisplayName("Báo đúng kết quả: OK, DECLINED, DOWN. Không ném lỗi")
    void reportsEveryResult() {
        for (PaymentResult result : PaymentResult.values()) {
            assertEquals(result, gateway(result).charge("PAY-1", new Money(330000)));
        }
    }

    @Test
    @DisplayName("Nhận mọi số tiền lớn hơn 0, kể cả 1đ")
    void acceptsSmallestAndLargeAmounts() {
        PaymentGateway gateway = gateway(PaymentResult.OK);
        assertEquals(PaymentResult.OK, gateway.charge("PAY-1", new Money(1)));
        assertEquals(PaymentResult.OK, gateway.charge("PAY-2", new Money(10_000_000_000L)));
    }

    @Test
    @DisplayName("Tên không rỗng và không đổi sau khi trừ tiền")
    void nameIsStable() {
        PaymentGateway gateway = gateway(PaymentResult.OK);
        String name = gateway.name();
        assertFalse(name.isBlank());
        gateway.charge("PAY-1", new Money(330000));
        assertEquals(name, gateway.name());
    }
}
