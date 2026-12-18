package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;

public class EmailService {
    public void sendOrderConfirmation(String customer, long orderId, Money total) {
        System.out.println("[EMAIL] Gửi tới " + customer + ": đơn #" + orderId + " đã thanh toán, tổng " + total.amount());
    }
}
