package io.github.tuantha8203.service;

import io.github.tuantha8203.repository.OrderRepository;

public class ReportService {

    private final OrderRepository orderRepository;

    public ReportService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }
}
