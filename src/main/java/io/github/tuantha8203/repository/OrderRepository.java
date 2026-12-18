package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.AppliedCoupon;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.OrderStatus;

import java.util.Optional;

// Lưu, đọc và đổi trạng thái đơn hàng
public interface OrderRepository {

    // trả về id do database sinh ra
    long insert(Order order);

    void insertCoupon(long orderId, AppliedCoupon coupon);

    void insertLine(long orderId, OrderLine line);

    Optional<Order> findById(long id);

    void updateStatus(long id, OrderStatus status);
}
