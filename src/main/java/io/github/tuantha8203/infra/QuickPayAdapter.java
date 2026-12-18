package io.github.tuantha8203.infra;

import io.github.tuantha8203.external.quickpay.QuickPayClient;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentResult;
import io.github.tuantha8203.service.PaymentSimulator;

import java.util.concurrent.atomic.AtomicInteger;

// Nơi duy nhất biết cách nói chuyện với QuickPay: callback, mã số kết quả
public class QuickPayAdapter implements PaymentGateway {

    private static final int SUCCESS = 0;
    private static final int INSUFFICIENT_FUNDS = 51;
    private static final int UNAVAILABLE = 91;
    private static final int NO_ANSWER = -1;

    private final QuickPayClient client;
    private final PaymentSimulator simulator;

    public QuickPayAdapter(QuickPayClient client, PaymentSimulator simulator) {
        this.client = client;
        this.simulator = simulator;
    }

    @Override
    public String name() {
        return "quickpay";
    }

    @Override
    public PaymentResult charge(String paymentRef, Money amount) {
        client.setSandboxResult(codeFor(simulator.nextResult()));

        // Callback được gọi ngay bên trong charge. Lambda không gán được biến cục bộ, nên cần một hộp chứa.
        AtomicInteger code = new AtomicInteger(NO_ANSWER);
        client.charge(paymentRef, amount.amount(), result -> code.set(result.code()));
        return switch (code.get()) {
            case SUCCESS -> PaymentResult.OK;
            case UNAVAILABLE, NO_ANSWER -> PaymentResult.DOWN;
            // Mã lạ thì không thử lại, vì không biết thử lại có an toàn không
            default -> PaymentResult.DECLINED;
        };
    }

    private static int codeFor(PaymentResult result) {
        return switch (result) {
            case OK -> SUCCESS;
            case DECLINED -> INSUFFICIENT_FUNDS;
            case DOWN -> UNAVAILABLE;
        };
    }
}
