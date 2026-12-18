package io.github.tuantha8203.service;

// Một việc phụ chạy sau khi đơn hàng thay đổi. Việc mà hỏng thì đơn bị sai thì không làm ở đây, làm trong OrderService
public interface OrderEventListener {

    // Ném lỗi thì OrderEvents ghi log, đơn hàng không bị ảnh hưởng
    void on(OrderEvent event);
}
