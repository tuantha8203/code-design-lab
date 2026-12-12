package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.repository.OrderRepository;

import java.time.LocalDate;
import java.util.List;

public class ReportService {

    private final OrderRepository orderRepository;

    public ReportService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public String revenue(LocalDate date) {
        long[] result = orderRepository.sumRevenueOn(date);
        return "revenue " + date + " orders=" + result[0] + " total=" + result[1];
    }

    public String topProducts(int limit) {
        List<String[]> rows = orderRepository.topProducts(limit);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(rows.get(i)[0]).append(" qty=").append(rows.get(i)[1]);
        }
        return sb.toString();
    }

    public String discounts() {
        List<String[]> rows = orderRepository.discountsByCoupon();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(rows.get(i)[0])
                    .append(" uses=").append(rows.get(i)[1])
                    .append(" discount=").append(rows.get(i)[2]);
        }
        return sb.toString();
    }

    public String exportCsv() {
        List<Order> orders = orderRepository.findAll();
        StringBuilder sb = new StringBuilder("order_id,date,customer,subtotal,discount,shipping,total");
        for (Order order : orders) {
            sb.append("\n")
                    .append(order.getId()).append(",")
                    .append(order.getCreatedOn()).append(",")
                    .append(order.getCustomer()).append(",")
                    .append(order.getSubtotal()).append(",")
                    .append(order.getDiscount()).append(",")
                    .append(order.getShipping()).append(",")
                    .append(order.getTotal());
        }
        return sb.toString();
    }
}
