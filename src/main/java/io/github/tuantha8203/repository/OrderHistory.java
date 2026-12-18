package io.github.tuantha8203.repository;

// Khách đã đặt bao nhiêu đơn. Luật đơn đầu tiên chỉ cần biết chừng này về đơn hàng
public interface OrderHistory {

    int countByCustomer(String customer);
}
