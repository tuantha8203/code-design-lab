package io.github.tuantha8203.service;

// Báo tin cho khách qua một kênh. Mỗi kênh là một object của class này
public class NotificationListener implements OrderEventListener {

    private final Notifier notifier;

    public NotificationListener(Notifier notifier) {
        this.notifier = notifier;
    }

    @Override
    public void on(OrderEvent event) {
        if (!notifier.send(event)) {
            throw new IllegalStateException("Không gửi được thông báo cho khách");
        }
    }
}
