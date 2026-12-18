package io.github.tuantha8203.service;

// Chỉ để chạy thử: quyết định lần thanh toán kế tiếp thành công hay thất bại. Dùng chung cho mọi cổng
public class PaymentSimulator {

    private String mode = "random";

    public void setMode(String mode) {
        this.mode = mode;
    }

    public boolean nextOutcome() {
        if (mode.equals("ok")) {
            return true;
        }
        if (mode.equals("fail")) {
            return false;
        }
        return Math.random() < 0.5;
    }
}
