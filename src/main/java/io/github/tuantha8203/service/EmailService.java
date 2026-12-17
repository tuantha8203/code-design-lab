package io.github.tuantha8203.service;

public class EmailService {

    private final CallLog callLog;

    public EmailService(CallLog callLog) {
        this.callLog = callLog;
    }

    public void sendOrderConfirmation(String customer, long orderId, long total) {
        System.out.println("[EMAIL] Gửi tới " + customer + ": đơn #" + orderId + " đã thanh toán, tổng " + total);
        callLog.add("EMAIL confirm " + customer + " order=" + orderId + " attempt=1 OK");
    }

    public void sendOrderCancellation(String customer, long orderId, long total) {
        System.out.println("[EMAIL] Gửi tới " + customer + ": đơn #" + orderId + " đã huỷ, hoàn " + total);
        callLog.add("EMAIL cancel " + customer + " order=" + orderId + " attempt=1 OK");
    }
}