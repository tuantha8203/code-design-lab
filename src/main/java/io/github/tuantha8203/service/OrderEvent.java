package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;

/*
 * Chuyện vừa xảy ra với một đơn hàng. Lúc phát đi thì việc đó đã xong.
 * Khi switch trên kiểu này thì đừng viết default: nhờ vậy ai xử lý lúc đặt cũng buộc phải nghĩ tới lúc hủy.
 */
public sealed interface OrderEvent {

    Order order();

    record OrderPlaced(Order order) implements OrderEvent {
    }

    record OrderCancelled(Order order) implements OrderEvent {
    }
}
