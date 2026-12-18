package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentResult;

// Bọc một cổng bất kỳ, ghi một dòng cho mỗi lần cổng đó bị gọi
public class LoggingPaymentGateway implements PaymentGateway {

    private final PaymentGateway inner;
    private final CallLog log;
    private String lastRef;
    private int attempt;

    public LoggingPaymentGateway(PaymentGateway inner, CallLog log) {
        this.inner = inner;
        this.log = log;
    }

    @Override
    public String name() {
        return inner.name();
    }

    @Override
    public PaymentResult charge(String paymentRef, Money amount) {
        // Lớp này không biết có ai đang thử lại. Cùng paymentRef là cùng một lần thanh toán, nên đếm theo mã đó
        attempt = paymentRef.equals(lastRef) ? attempt + 1 : 1;
        lastRef = paymentRef;

        PaymentResult result = inner.charge(paymentRef, amount);
        log.add("PAY " + name() + " amount=" + amount.amount() + " attempt=" + attempt + " " + result);
        return result;
    }
}
