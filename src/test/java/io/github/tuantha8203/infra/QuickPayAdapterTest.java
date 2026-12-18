package io.github.tuantha8203.infra;

import io.github.tuantha8203.external.quickpay.QuickPayClient;
import io.github.tuantha8203.external.quickpay.QuickPayResult;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentSimulator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Adapter dịch đúng giữa PaymentGateway và QuickPay (CR5)
class QuickPayAdapterTest {

    private final PaymentSimulator simulator = new PaymentSimulator();

    @Test
    @DisplayName("Mã 0 là thành công, mã 51 là bị từ chối")
    void translatesResultCode() {
        QuickPayAdapter adapter = new QuickPayAdapter(new QuickPayClient("shop"), simulator);

        simulator.setMode("ok");
        assertTrue(adapter.charge("PAY-1", new Money(330000)));
        simulator.setMode("fail");
        assertFalse(adapter.charge("PAY-2", new Money(330000)));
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
        simulator.setMode("ok");

        assertFalse(new QuickPayAdapter(silent, simulator).charge("PAY-1", new Money(330000)));
        assertEquals(List.of("PAY-1 330000"), calls);
    }
}
