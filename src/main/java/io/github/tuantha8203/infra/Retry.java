package io.github.tuantha8203.infra;

import java.util.function.Predicate;
import java.util.function.Supplier;

// Cách thử lại dùng chung cho thu tiền, hoàn tiền và gửi SMS
final class Retry {

    // Tính cả lần đầu
    private static final int MAX_ATTEMPTS = 3;

    private Retry() {
    }

    static <R> R whileFailing(Predicate<R> failed, Supplier<R> call) {
        R result = call.get();
        for (int attempt = 2; attempt <= MAX_ATTEMPTS && failed.test(result); attempt++) {
            result = call.get();
        }
        return result;
    }
}
