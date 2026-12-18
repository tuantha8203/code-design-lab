package io.github.tuantha8203.fake;

import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentGatewayContract;

class RecordingPaymentGatewayTest extends PaymentGatewayContract {

    @Override
    protected PaymentGateway gateway(boolean accepts) {
        RecordingPaymentGateway gateway = new RecordingPaymentGateway("test");
        gateway.accepts = accepts;
        return gateway;
    }
}
