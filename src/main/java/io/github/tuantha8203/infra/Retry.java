package io.github.tuantha8203.infra;

import io.github.tuantha8203.service.PaymentResult;

import java.util.function.Supplier;

// Cách thử lại dùng chung cho thu tiền và hoàn tiền
final class Retry {

    // Tính cả lần đầu
    private static final int MAX_ATTEMPTS = 3;

    private Retry() {
    }

    static PaymentResult whileDown(Supplier<PaymentResult> call) {
        PaymentResult result = call.get();
        for (int attempt = 2; attempt <= MAX_ATTEMPTS && result == PaymentResult.DOWN; attempt++) {
            result = call.get();
        }
        return result;
    }
}
