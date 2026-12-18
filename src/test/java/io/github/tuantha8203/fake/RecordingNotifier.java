package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.Notifier;

import java.util.ArrayList;
import java.util.List;

// Không gửi gì cả, chỉ ghi lại để test kiểm tra
public class RecordingNotifier implements Notifier {

    public record Sent(String customer, long orderId, Money total) {
    }

    public final List<Sent> sent = new ArrayList<>();
    public final List<Sent> cancelled = new ArrayList<>();

    @Override
    public void sendOrderConfirmation(String customer, long orderId, Money total) {
        sent.add(new Sent(customer, orderId, total));
    }

    @Override
    public void sendOrderCancellation(String customer, long orderId, Money total) {
        cancelled.add(new Sent(customer, orderId, total));
    }
}
