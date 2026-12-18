package io.github.tuantha8203.infra;

import io.github.tuantha8203.external.quickpay.QuickPayClient;
import io.github.tuantha8203.external.quickpay.QuickPayResult;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentGatewayContract;
import io.github.tuantha8203.service.PaymentSimulator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

// Ngoài hợp đồng chung, adapter còn phải dịch đúng sang QuickPay (CR5)
class QuickPayAdapterTest extends PaymentGatewayContract {

    @Override
    protected PaymentGateway gateway(boolean accepts) {
        return new QuickPayAdapter(new QuickPayClient("shop"), simulator(accepts));
    }

    private static PaymentSimulator simulator(boolean accepts) {
        PaymentSimulator simulator = new PaymentSimulator();
        simulator.setMode(accepts ? "ok" : "fail");
        return simulator;
    }

    @Test
    @DisplayName("Chuyển đúng mã tham chiếu và số tiền, và không được trả lời thì coi như thất bại")
    void passesArgumentsAndTreatsSilenceAsFailure() {
        List<String> calls = new ArrayList<>();
        QuickPayClient silent = new QuickPayClient("shop") {
            @Override
            public void charge(String orderRef, long amount, Consumer<QuickPayResult> onResult) {
                calls.add(orderRef + " " + amount);
            }
        };

        assertFalse(new QuickPayAdapter(silent, simulator(true)).charge("PAY-1", new Money(330000)));
        assertEquals(List.of("PAY-1 330000"), calls);
    }
}
