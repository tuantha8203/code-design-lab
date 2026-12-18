package io.github.tuantha8203.infra;

import io.github.tuantha8203.service.Notifier;
import io.github.tuantha8203.service.OrderEvent;
import io.github.tuantha8203.service.SmsSimulator;

public class ConsoleSmsNotifier implements Notifier {

    private final SmsSimulator simulator;

    public ConsoleSmsNotifier(SmsSimulator simulator) {
        this.simulator = simulator;
    }

    @Override
    public boolean send(OrderEvent event) {
        if (!simulator.nextSucceeds()) {
            return false;
        }
        System.out.println("[SMS] " + OrderMessage.of(event));
        return true;
    }
}
