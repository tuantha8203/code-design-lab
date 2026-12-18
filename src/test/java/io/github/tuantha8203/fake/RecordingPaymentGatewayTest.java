package io.github.tuantha8203.fake;

import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentGatewayContract;
import io.github.tuantha8203.service.PaymentResult;

class RecordingPaymentGatewayTest extends PaymentGatewayContract {

    @Override
    protected PaymentGateway gateway(PaymentResult answer) {
        return new RecordingPaymentGateway("test").willAnswer(answer);
    }
}
