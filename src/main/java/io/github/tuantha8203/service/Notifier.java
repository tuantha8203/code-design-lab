package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;

// Báo cho khách biết chuyện xảy ra với đơn. Nghiệp vụ không cần biết gửi bằng cách nào
public interface Notifier {

    void sendOrderConfirmation(String customer, long orderId, Money total);

    void sendOrderCancellation(String customer, long orderId, Money total);
}
