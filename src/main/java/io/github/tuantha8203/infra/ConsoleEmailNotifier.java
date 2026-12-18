package io.github.tuantha8203.infra;

import io.github.tuantha8203.service.Notifier;
import io.github.tuantha8203.service.OrderEvent;

public class ConsoleEmailNotifier implements Notifier {

    @Override
    public boolean send(OrderEvent event) {
        System.out.println("[EMAIL] " + OrderMessage.of(event));
        return true;
    }
}
