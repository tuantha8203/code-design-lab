package io.github.tuantha8203.service;

import io.github.tuantha8203.fake.RecordingPaymentGateway;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Chọn cổng và luật đơn 0đ (CR5). Test đầu-cuối không thấy được cổng nào thật sự bị gọi
class PaymentServiceTest {

    private static final Money AMOUNT = new Money(330000);

    private final RecordingPaymentGateway first = new RecordingPaymentGateway("first");
    private final RecordingPaymentGateway second = new RecordingPaymentGateway("second");
    private final PaymentService payment = new PaymentService(List.of(first, second), List.of());

    private void assertCharged(List<Money> byFirst, List<Money> bySecond) {
        assertEquals(byFirst, first.charged);
        assertEquals(bySecond, second.charged);
    }

    @Test
    @DisplayName("Chưa chọn thì dùng cổng đầu tiên")
    void firstGatewayIsDefault() {
        payment.pay(AMOUNT);
        assertCharged(List.of(AMOUNT), List.of());
    }

    @Test
    @DisplayName("Chọn cổng nào thì chỉ gọi cổng đó")
    void onlySelectedGatewayIsCharged() {
        payment.selectGateway("second");
        payment.pay(AMOUNT);
        assertCharged(List.of(), List.of(AMOUNT));
    }

    @Test
    @DisplayName("Tên cổng lạ thì báo lỗi và giữ cổng đang chọn")
    void unknownGateway() {
        payment.selectGateway("second");
        ShopException error = assertThrows(ShopException.class, () -> payment.selectGateway("momo"));
        assertEquals(ErrorCode.PAYMENT_GATEWAY_NOT_FOUND, error.code());

        payment.pay(AMOUNT);
        assertCharged(List.of(), List.of(AMOUNT));
    }

    @Test
    @DisplayName("Số tiền 0đ thì thành công mà không gọi cổng nào")
    void zeroAmountIsNotCharged() {
        first.willAnswer(PaymentResult.DECLINED);
        assertTrue(payment.pay(new Money(0)));
        assertCharged(List.of(), List.of());
    }
}
