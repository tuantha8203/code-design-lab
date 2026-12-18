package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.repository.CustomerRepository;

// Mỗi 10.000đ khách trả được 1 điểm. Hủy đơn thì trừ lại đúng số đã cộng
public class LoyaltyPointsListener implements OrderEventListener {

    private static final long VND_PER_POINT = 10000;

    private final CustomerRepository customerRepository;

    public LoyaltyPointsListener(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public void on(OrderEvent event) {
        Order order = event.order();
        long points = order.price().total().amount() / VND_PER_POINT;
        long change = switch (event) {
            case OrderEvent.OrderPlaced _ -> points;
            case OrderEvent.OrderCancelled _ -> -points;
        };
        customerRepository.addPoints(order.customer(), change);
    }
}
