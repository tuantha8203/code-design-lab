package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.repository.OrderRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// Giống bản JDBC: insert chỉ lưu đơn, dòng hàng phải lưu riêng bằng insertLine
public class InMemoryOrderRepository implements OrderRepository {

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
    public Order findById(long id) {
        return orders.get(id);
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

    @Override
    public List<Order> findAll() {
        return List.copyOf(orders.values());
    }

    // Ba method báo cáo: test tính giá và checkout không cần, nhưng interface bắt phải có (xem plan S4)

    @Override
    public long[] sumRevenueOn(LocalDate date) {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<String[]> topProducts(int limit) {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<String[]> discountsByCoupon() {
        throw new UnsupportedOperationException();
    }

    private static Order copy(Order order, long id, String status, List<OrderLine> lines) {
        return new Order(id, order.customer(), status, order.couponCode(), order.subtotal(), order.discount(), order.shipping(), order.total(), order.createdOn(), lines);
    }
}
