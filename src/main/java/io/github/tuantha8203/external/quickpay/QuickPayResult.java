package io.github.tuantha8203.external.quickpay;

public record QuickPayResult(String transactionId, int code) {
    // code: 0 = thành công, 51 = tài khoản không đủ tiền
}