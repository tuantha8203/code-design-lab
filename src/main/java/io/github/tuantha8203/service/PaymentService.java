package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;

public class PaymentService {
    private String mode = "random";

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    // trả về true nếu thanh toán thành công
    public boolean pay(Money amount) {
        if (mode.equals("ok")) {
            return true;
        }
        if (mode.equals("fail")) {
            return false;
        }
        return Math.random() < 0.5;
    }
}
