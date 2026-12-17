package io.github.tuantha8203.service;

import io.github.tuantha8203.external.quickpay.QuickPayClient;

public class PaymentService {
    private String mode = "random";
    private String gateway = "fakepay";
    private final QuickPayClient quickPayClient;

    public PaymentService(QuickPayClient quickPayClient) {
        this.quickPayClient = quickPayClient;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    // trả về true nếu thanh toán thành công
    public boolean pay(long amount) {
        // luật đơn 0đ: không gọi cổng nào
        if (amount == 0) {
            return true;
        }

        if (gateway.equals("quickpay")) {
            // dịch mode sang mã sandbox của QuickPay
            int sandboxCode;
            if (mode.equals("ok")) {
                sandboxCode = 0;
            } else if (mode.equals("fail")) {
                sandboxCode = 51;
            } else {
                sandboxCode = Math.random() < 0.5 ? 0 : 51;
            }
            quickPayClient.setSandboxResult(sandboxCode);

            // tự sinh mã tham chiếu, checkout không cần biết
            String orderRef = "ORDER-" + System.currentTimeMillis();

            // callback chạy đồng bộ: dùng "hộp chứa" để lấy kết quả ra khỏi lambda
            int[] resultCode = new int[1];
            quickPayClient.charge(orderRef, amount, result -> resultCode[0] = result.code());
            return resultCode[0] == 0;
        }

        // fakepay
        if (mode.equals("ok")) {
            return true;
        }
        if (mode.equals("fail")) {
            return false;
        }
        return Math.random() < 0.5;
    }

    // CR7: hoàn tiền qua đúng cổng đã thu tiền đơn (không phải cổng đang chọn)
    // trả về true nếu hoàn tiền thành công
    public boolean refund(String orderGateway, long amount) {
        // đơn 0đ: lúc thu không gọi cổng, lúc hoàn cũng không gọi
        if (amount == 0) {
            return true;
        }

        if (orderGateway.equals("quickpay")) {
            // SDK QuickPay chỉ có charge, không có hàm hoàn tiền
            throw new RuntimeException("REFUND_NOT_SUPPORTED");
        }

        // fakepay
        if (mode.equals("ok")) {
            return true;
        }
        if (mode.equals("fail")) {
            return false;
        }
        return Math.random() < 0.5;
    }
}
