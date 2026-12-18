package io.github.tuantha8203.service;

// Một kênh báo tin cho khách. Nghiệp vụ không cần biết gửi bằng cách nào
public interface Notifier {

    // Trả về true nếu đã gửi, false nếu kênh đang lỗi tạm thời
    boolean send(OrderEvent event);
}
