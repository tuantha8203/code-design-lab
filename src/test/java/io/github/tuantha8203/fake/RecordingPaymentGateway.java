package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentGateway;

import java.util.ArrayList;
import java.util.List;

// Nhớ lại các lần bị gọi, và trả lời theo ý của test
public class RecordingPaymentGateway implements PaymentGateway {

    public final List<Money> charged = new ArrayList<>();
    public boolean accepts = true;
    private final String name;

    public RecordingPaymentGateway(String name) {
        this.name = name;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean charge(String paymentRef, Money amount) {
        charged.add(amount);
        return accepts;
    }
}
