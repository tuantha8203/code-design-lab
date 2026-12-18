package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.service.OrderEvent;

// Nội dung báo cho khách, dùng chung cho mọi kênh
final class OrderMessage {

    private OrderMessage() {
    }

    static String of(OrderEvent event) {
        Order order = event.order();
        String what = switch (event) {
            case OrderEvent.OrderPlaced _ -> " đã thanh toán, tổng ";
            case OrderEvent.OrderCancelled _ -> " đã hủy, hoàn ";
        };
        return "Gửi tới " + order.customer() + ": đơn #" + order.id() + what + order.price().total().amount();
    }
}
