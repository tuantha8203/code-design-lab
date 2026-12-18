package io.github.tuantha8203.service;

import java.util.List;

// Báo cho những người nghe, lần lượt theo thứ tự trong danh sách, chạy ngay trong cùng luồng.
// Người nghe nào bị lỗi thì ghi log rồi gọi người kế tiếp
public class OrderEvents {

    private static final System.Logger LOG = System.getLogger(OrderEvents.class.getName());

    private final List<OrderEventListener> listeners;

    public OrderEvents(List<OrderEventListener> listeners) {
        this.listeners = List.copyOf(listeners);
    }

    public void publish(OrderEvent event) {
        for (OrderEventListener listener : listeners) {
            try {
                listener.on(event);
            } catch (RuntimeException e) {
                // Đơn đã xong rồi. Để lỗi bay ra thì khách tưởng đơn hỏng, đặt lại và bị trừ tiền hai lần
                LOG.log(System.Logger.Level.ERROR, "Việc phụ " + listener.getClass().getSimpleName() + " bị lỗi với "
                        + event.getClass().getSimpleName() + " của đơn #" + event.order().id(), e);
            }
        }
    }
}
