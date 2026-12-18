package io.github.tuantha8203.service;

public enum PaymentResult {
    OK,
    // Bị từ chối: thử lại cũng vậy
    DECLINED,
    // Lỗi tạm thời hoặc không trả lời, nên không chắc tiền đã bị trừ hay chưa: có thể thử lại
    DOWN
}
