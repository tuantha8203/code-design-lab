package io.github.tuantha8203.service;

public class EmailService {
    public void sendOrderConfirmation(String customer, long orderId, long total) {
        System.out.println("[EMAIL] Gửi tới " + customer + ": đơn #" + orderId + " đã thanh toán, tổng " + total);
    }

    public void sendOrderCancellation(String customer, long orderId, long total) {
        System.out.println("[EMAIL] Gửi tới " + customer + ": đơn #" + orderId + " đã huỷ, hoàn " + total);
    }
}
