package io.github.tuantha8203.service;

public class SmsService {

    private String mode = "ok";

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public void sendOrderConfirmation(String customer, long orderId, long total) {
        if (mode.equals("fail")) {
            throw new RuntimeException("SMS_GATEWAY_DOWN");
        }
        System.out.println("[SMS] Gửi tới " + customer + ": đơn #" + orderId + " đã thanh toán, tổng " + total);
    }

    public void sendOrderCancellation(String customer, long orderId, long total) {
        if (mode.equals("fail")) {
            throw new RuntimeException("SMS_GATEWAY_DOWN");
        }
        System.out.println("[SMS] Gửi tới " + customer + ": đơn #" + orderId + " đã huỷ, hoàn " + total);
    }
}
