package io.github.tuantha8203.external.quickpay;

import java.util.function.Consumer;

public class QuickPayClient {

    private final String merchantId;
    private int sandboxCode = 0;
    private int sequence = 0;

    public QuickPayClient(String merchantId) {
        this.merchantId = merchantId;
    }

    // chỉ có ở môi trường sandbox: ép kết quả trả về cho mọi giao dịch
    public void setSandboxResult(int code) {
        this.sandboxCode = code;
    }

    // Trừ tiền. Kết quả KHÔNG trả về qua giá trị return, mà gọi lại qua onResult.
    // Ném IllegalArgumentException nếu orderRef rỗng hoặc amount <= 0.
    public void charge(String orderRef, long amount, Consumer<QuickPayResult> onResult) {
        if (orderRef == null || orderRef.isBlank()) {
            throw new IllegalArgumentException("orderRef is required");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        sequence++;
        onResult.accept(new QuickPayResult("QP-" + merchantId + "-" + sequence, sandboxCode));
    }
}