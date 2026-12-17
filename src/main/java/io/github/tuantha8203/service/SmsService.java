package io.github.tuantha8203.service;

public class SmsService {

    // CR8: tối đa 3 lần thử, tính cả lần đầu
    private static final int MAX_ATTEMPTS = 3;

    private String mode = "ok";
    private int downRemaining = 0; // CR8: số lần gửi tiếp theo còn phải trả DOWN
    private final CallLog callLog;

    public SmsService(CallLog callLog) {
        this.callLog = callLog;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    // CR8: n lần gửi tiếp theo trả DOWN, sau đó về ok
    public void setDown(int count) {
        if (count <= 0) {
            this.mode = "ok";
            this.downRemaining = 0;
            return;
        }
        this.mode = "down";
        this.downRemaining = count;
    }

    public void sendOrderConfirmation(String customer, long orderId, long total) {
        send("confirm", customer, orderId, "đơn #" + orderId + " đã thanh toán, tổng " + total);
    }

    public void sendOrderCancellation(String customer, long orderId, long total) {
        send("cancel", customer, orderId, "đơn #" + orderId + " đã huỷ, hoàn " + total);
    }

    // CR8: thử tối đa MAX_ATTEMPTS lần, mỗi lần ghi một dòng log; hết lượt thì ném lỗi như CR6
    private void send(String kind, String customer, long orderId, String message) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String result = nextResult();
            callLog.add("SMS " + kind + " " + customer + " order=" + orderId + " attempt=" + attempt + " " + result);
            if (result.equals("OK")) {
                System.out.println("[SMS] Gửi tới " + customer + ": " + message);
                return;
            }
        }
        throw new RuntimeException("SMS_GATEWAY_DOWN");
    }

    // fail = cổng SMS sập hẳn (luôn DOWN); down = DOWN vài lần rồi về ok
    private String nextResult() {
        if (mode.equals("fail")) {
            return "DOWN";
        }
        if (mode.equals("down")) {
            downRemaining--;
            if (downRemaining <= 0) {
                mode = "ok";
            }
            return "DOWN";
        }
        return "OK";
    }
}