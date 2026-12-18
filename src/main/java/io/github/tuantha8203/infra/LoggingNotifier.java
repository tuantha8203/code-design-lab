package io.github.tuantha8203.infra;

import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.Notifier;
import io.github.tuantha8203.service.OrderEvent;

// Bọc một Notifier, ghi một dòng cho mỗi lần gửi. channel là tên kênh trong log, ví dụ EMAIL
public class LoggingNotifier implements Notifier {

    private final Notifier inner;
    private final String channel;
    private final CallLog log;
    private final AttemptCounter attempts = new AttemptCounter();

    public LoggingNotifier(Notifier inner, String channel, CallLog log) {
        this.inner = inner;
        this.channel = channel;
        this.log = log;
    }

    @Override
    public boolean send(OrderEvent event) {
        String action = switch (event) {
            case OrderEvent.OrderPlaced _ -> "confirm";
            case OrderEvent.OrderCancelled _ -> "cancel";
        };
        String message = action + " " + event.order().customer() + " order=" + event.order().id();
        int attempt = attempts.next(message);

        boolean sent = inner.send(event);
        log.add(channel + " " + message + " attempt=" + attempt + " " + (sent ? "OK" : "DOWN"));
        return sent;
    }
}
