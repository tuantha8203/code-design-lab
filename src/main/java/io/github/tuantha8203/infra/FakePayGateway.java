package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentResult;
import io.github.tuantha8203.service.PaymentSimulator;

// Cổng giả lập của chính mình, nên cài thẳng PaymentGateway, không cần adapter
public class FakePayGateway implements PaymentGateway {

    private final PaymentSimulator simulator;

    public FakePayGateway(PaymentSimulator simulator) {
        this.simulator = simulator;
    }

    @Override
    public String name() {
        return "fakepay";
    }

    @Override
    public PaymentResult charge(String paymentRef, Money amount) {
        return simulator.nextResult();
    }
}
