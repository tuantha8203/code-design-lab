package io.github.tuantha8203.infra;

import io.github.tuantha8203.service.Notifier;
import io.github.tuantha8203.service.OrderEvent;

// Bọc một Notifier, gửi lại khi kênh đó lỗi tạm thời
public class RetryingNotifier implements Notifier {

    private final Notifier inner;

    public RetryingNotifier(Notifier inner) {
        this.inner = inner;
    }

    @Override
    public boolean send(OrderEvent event) {
        return Retry.whileFailing(sent -> !sent, () -> inner.send(event));
    }
}
