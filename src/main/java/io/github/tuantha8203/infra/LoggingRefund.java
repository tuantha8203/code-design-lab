package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.PaymentResult;
import io.github.tuantha8203.service.Refundable;

// Bọc một cổng hoàn tiền được, ghi một dòng cho mỗi lần cổng đó bị gọi
public class LoggingRefund implements Refundable {

    private final Refundable inner;
    private final CallLog log;
    private final AttemptCounter attempts = new AttemptCounter();

    public LoggingRefund(Refundable inner, CallLog log) {
        this.inner = inner;
        this.log = log;
    }

    @Override
    public String name() {
        return inner.name();
    }

    @Override
    public PaymentResult refund(String refundRef, Money amount) {
        int attempt = attempts.next(refundRef);
        PaymentResult result = inner.refund(refundRef, amount);
        log.add("REFUND " + name() + " amount=" + amount.amount() + " attempt=" + attempt + " " + result);
        return result;
    }
}
