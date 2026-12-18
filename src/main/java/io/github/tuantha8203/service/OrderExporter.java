package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;

import java.util.List;

// Một định dạng xuất đơn hàng. Thêm định dạng là thêm một class và một dòng trong Main
public interface OrderExporter {

    String export(List<Order> orders);
}
