package io.github.tuantha8203.infra;

import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentGatewayContract;
import io.github.tuantha8203.service.PaymentResult;

class FakePayGatewayTest extends PaymentGatewayContract {

    @Override
    protected PaymentGateway gateway(PaymentResult answer) {
        return new FakePayGateway(simulator(answer));
    }
}
