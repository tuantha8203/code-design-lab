package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.repository.CouponUsage;
import io.github.tuantha8203.repository.OrderRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

// Giống bản JDBC: insert chỉ lưu đơn, dòng hàng phải lưu riêng bằng insertLine
public class InMemoryOrderRepository implements OrderRepository, CouponUsage {

    private final Map<Long, Order> orders = new TreeMap<>();

    @Override
    public long insert(Order order) {
        long id = orders.size() + 1;
        orders.put(id, copy(order, id, order.status(), List.of()));
        return id;
    }

    @Override
    public void insertLine(long orderId, OrderLine line) {
        Order order = orders.get(orderId);
        List<OrderLine> lines = new ArrayList<>(order.lines());
        lines.add(line);
        orders.put(orderId, copy(order, orderId, order.status(), lines));
    }

    @Override
    public Optional<Order> findById(long id) {
        return Optional.ofNullable(orders.get(id));
    }

    @Override
    public int countByCoupon(CouponCode couponCode) {
        return (int) orders.values().stream().filter(order -> couponCode.equals(order.couponCode())).count();
    }

    @Override
    public int countByCustomerAndCoupon(String customer, CouponCode couponCode) {
        return (int) orders.values().stream().filter(order -> order.customer().equals(customer) && couponCode.equals(order.couponCode())).count();
    }

    @Override
    public void updateStatus(long id, String status) {
        Order order = orders.get(id);
        orders.put(id, copy(order, id, status, order.lines()));
    }

    // Chỉ để test kiểm tra có những đơn nào
    public List<Order> findAll() {
        return List.copyOf(orders.values());
    }

    private static Order copy(Order order, long id, String status, List<OrderLine> lines) {
        return new Order(id, order.customer(), status, order.couponCode(), order.subtotal(), order.discount(), order.shipping(), order.total(), order.createdOn(), lines);
    }
}
