package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 * Lời hứa của PaymentGateway, chạy cho mọi cổng (S3). Thêm cổng mới thì thêm một class kế thừa class này.
 * Không thử số tiền 0đ: hợp đồng không hứa gì về nó, nên mỗi cổng được quyền làm khác nhau.
 */
public abstract class PaymentGatewayContract {

    // Cổng luôn chấp nhận nếu accepts là true, luôn từ chối nếu là false
    protected abstract PaymentGateway gateway(boolean accepts);

    @Test
    @DisplayName("Trừ được tiền thì trả về true")
    void acceptedChargeReturnsTrue() {
        assertTrue(gateway(true).charge("PAY-1", new Money(330000)));
    }

    @Test
    @DisplayName("Bị từ chối thì trả về false, không ném lỗi")
    void declinedChargeReturnsFalse() {
        assertFalse(gateway(false).charge("PAY-1", new Money(330000)));
    }

    @Test
    @DisplayName("Nhận mọi số tiền lớn hơn 0, kể cả 1đ")
    void acceptsSmallestAndLargeAmounts() {
        PaymentGateway gateway = gateway(true);
        assertTrue(gateway.charge("PAY-1", new Money(1)));
        assertTrue(gateway.charge("PAY-2", new Money(10_000_000_000L)));
    }

    @Test
    @DisplayName("Tên không rỗng và không đổi sau khi trừ tiền")
    void nameIsStable() {
        PaymentGateway gateway = gateway(true);
        String name = gateway.name();
        assertFalse(name.isBlank());
        gateway.charge("PAY-1", new Money(330000));
        assertEquals(name, gateway.name());
    }
}
