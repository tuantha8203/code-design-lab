package io.github.tuantha8203.service;

import io.github.tuantha8203.external.quickpay.QuickPayClient;

public class PaymentService {

    // CR8: tối đa 3 lần thử, tính cả lần đầu
    private static final int MAX_ATTEMPTS = 3;

    private String mode = "random";
    private int downRemaining = 0; // CR8: số lần gọi tiếp theo còn phải trả DOWN
    private String gateway = "fakepay";
    private final QuickPayClient quickPayClient;
    private final CallLog callLog;

    public PaymentService(QuickPayClient quickPayClient, CallLog callLog) {
        this.quickPayClient = quickPayClient;
        this.callLog = callLog;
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

    // CR8: n lần gọi cổng tiếp theo trả DOWN, sau đó về ok
    public void setDown(int count) {
        if (count <= 0) {
            this.mode = "ok";
            this.downRemaining = 0;
            return;
        }
        this.mode = "down";
        this.downRemaining = count;
    }

    // trả về true nếu thanh toán thành công
    public boolean pay(long amount) {
        // luật đơn 0đ: không gọi cổng nào
        if (amount == 0) {
            return true;
        }
        return callWithRetry("PAY", gateway, amount);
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
        return callWithRetry("REFUND", orderGateway, amount);
    }

    // CR8: thử tối đa MAX_ATTEMPTS lần, mỗi lần ghi một dòng log
    // OK -> true; DECLINED -> false ngay; DOWN -> thử lại; hết lượt -> false
    private boolean callWithRetry(String kind, String gatewayName, long amount) {
        // sinh MỘT lần cho cả các lần thử: cổng thật dựa vào mã này để không trừ tiền hai lần
        String orderRef = "ORDER-" + System.currentTimeMillis();

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String result = attempt(gatewayName, amount, orderRef);
            callLog.add(kind + " " + gatewayName + " amount=" + amount + " attempt=" + attempt + " " + result);
            if (result.equals("OK")) {
                return true;
            }
            if (result.equals("DECLINED")) {
                return false;
            }
        }
        return false;
    }

    // CR8: gọi cổng MỘT lần, trả về "OK" / "DECLINED" / "DOWN"
    private String attempt(String gatewayName, long amount, String orderRef) {
        String expected = nextResult();

        if (!gatewayName.equals("quickpay")) {
            // fakepay: kết quả chính là chế độ giả lập
            return expected;
        }

        // quickpay: dịch sang mã sandbox, gọi SDK, rồi dịch mã trả về ngược lại
        int sandboxCode;
        if (expected.equals("OK")) {
            sandboxCode = 0;
        } else if (expected.equals("DECLINED")) {
            sandboxCode = 51;
        } else {
            sandboxCode = 91;
        }
        quickPayClient.setSandboxResult(sandboxCode);

        // callback chạy đồng bộ: dùng "hộp chứa" để lấy kết quả ra khỏi lambda
        int[] resultCode = new int[1];
        quickPayClient.charge(orderRef, amount, result -> resultCode[0] = result.code());

        if (resultCode[0] == 0) {
            return "OK";
        }
        if (resultCode[0] == 91) {
            return "DOWN";
        }
        return "DECLINED";
    }

    // CR8: đọc chế độ giả lập, trả về kết quả của lần gọi tiếp theo
    private String nextResult() {
        if (mode.equals("ok")) {
            return "OK";
        }
        if (mode.equals("fail")) {
            return "DECLINED";
        }
        if (mode.equals("down")) {
            downRemaining--;
            if (downRemaining <= 0) {
                mode = "ok";
            }
            return "DOWN";
        }
        // random
        return Math.random() < 0.5 ? "OK" : "DECLINED";
    }
}