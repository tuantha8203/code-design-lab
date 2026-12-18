package io.github.tuantha8203.infra;

import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentGatewayContract;
import io.github.tuantha8203.service.PaymentSimulator;

class FakePayGatewayTest extends PaymentGatewayContract {

    @Override
    protected PaymentGateway gateway(boolean accepts) {
        PaymentSimulator simulator = new PaymentSimulator();
        simulator.setMode(accepts ? "ok" : "fail");
        return new FakePayGateway(simulator);
    }
}
