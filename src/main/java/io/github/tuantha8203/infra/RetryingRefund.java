package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentResult;
import io.github.tuantha8203.service.Refundable;

// Bọc một cổng hoàn tiền được, gọi lại khi cổng đó lỗi tạm thời
public class RetryingRefund implements Refundable {

    private final Refundable inner;

    public RetryingRefund(Refundable inner) {
        this.inner = inner;
    }

    @Override
    public String name() {
        return inner.name();
    }

    @Override
    public PaymentResult refund(String refundRef, Money amount) {
        return Retry.whileFailing(result -> result == PaymentResult.DOWN, () -> inner.refund(refundRef, amount));
    }
}
