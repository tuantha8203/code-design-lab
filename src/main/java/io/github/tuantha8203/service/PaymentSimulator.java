package io.github.tuantha8203.service;

// Chỉ để chạy thử: quyết định kết quả của lần gọi cổng kế tiếp. Dùng chung cho mọi cổng
public class PaymentSimulator {

    private String mode = "random";
    private int downRemaining = 0;

    public void setMode(String mode) {
        this.mode = mode;
        this.downRemaining = 0;
    }

    // Vài lần gọi kế tiếp lỗi tạm thời, sau đó luôn thành công
    public void setDown(int times) {
        this.mode = "ok";
        this.downRemaining = times;
    }

    public PaymentResult nextResult() {
        if (downRemaining > 0) {
            downRemaining--;
            return PaymentResult.DOWN;
        }
        if (mode.equals("ok")) {
            return PaymentResult.OK;
        }
        if (mode.equals("fail")) {
            return PaymentResult.DECLINED;
        }
        return Math.random() < 0.5 ? PaymentResult.OK : PaymentResult.DECLINED;
    }
}
