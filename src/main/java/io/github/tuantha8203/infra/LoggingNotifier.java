package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.Notifier;

// Bọc một Notifier, ghi một dòng cho mỗi lần gửi. channel là tên kênh trong log, ví dụ EMAIL
public class LoggingNotifier implements Notifier {

    private final Notifier inner;
    private final String channel;
    private final CallLog log;

    public LoggingNotifier(Notifier inner, String channel, CallLog log) {
        this.inner = inner;
        this.channel = channel;
        this.log = log;
    }

    @Override
    public void sendOrderConfirmation(String customer, long orderId, Money total) {
        inner.sendOrderConfirmation(customer, orderId, total);
        addLine("confirm", customer, orderId);
    }

    @Override
    public void sendOrderCancellation(String customer, long orderId, Money total) {
        inner.sendOrderCancellation(customer, orderId, total);
        addLine("cancel", customer, orderId);
    }

    // Notifier chưa có cách báo lỗi và chưa ai thử lại, nên luôn là lần 1 và OK
    private void addLine(String action, String customer, long orderId) {
        log.add(channel + " " + action + " " + customer + " order=" + orderId + " attempt=1 OK");
    }
}
