package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentResult;

// Bọc một cổng bất kỳ, gọi lại khi cổng đó lỗi tạm thời
public class RetryingPaymentGateway implements PaymentGateway {

    // Tính cả lần đầu
    private static final int MAX_ATTEMPTS = 3;

    private final PaymentGateway inner;

    public RetryingPaymentGateway(PaymentGateway inner) {
        this.inner = inner;
    }

    @Override
    public String name() {
        return inner.name();
    }

    @Override
    public PaymentResult charge(String paymentRef, Money amount) {
        // Giữ nguyên paymentRef để cổng nhận ra đây là lần thanh toán cũ, không trừ tiền thêm lần nữa
        PaymentResult result = inner.charge(paymentRef, amount);
        for (int attempt = 2; attempt <= MAX_ATTEMPTS && result == PaymentResult.DOWN; attempt++) {
            result = inner.charge(paymentRef, amount);
        }
        return result;
    }
}
