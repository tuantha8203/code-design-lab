package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.Notifier;

public class ConsoleEmailNotifier implements Notifier {

    @Override
    public void sendOrderConfirmation(String customer, long orderId, Money total) {
        System.out.println("[EMAIL] Gửi tới " + customer + ": đơn #" + orderId + " đã thanh toán, tổng " + total.amount());
    }

    @Override
    public void sendOrderCancellation(String customer, long orderId, Money total) {
        System.out.println("[EMAIL] Gửi tới " + customer + ": đơn #" + orderId + " đã hủy, hoàn " + total.amount());
    }
}
