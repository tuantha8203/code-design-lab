package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.AppliedCoupon;
import io.github.tuantha8203.model.CancelledState;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.OrderState;
import io.github.tuantha8203.repository.CouponUsage;
import io.github.tuantha8203.repository.OrderRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

// Giống bản JDBC: insert chỉ lưu đơn, mã và dòng hàng phải lưu riêng bằng insertCoupon và insertLine
public class InMemoryOrderRepository implements OrderRepository, CouponUsage {

    private final Map<Long, Order> orders = new TreeMap<>();

    @Override
    public long insert(Order order) {
        long id = orders.size() + 1;
        orders.put(id, copy(order, id, order.state(), List.of(), List.of()));
        return id;
    }

    @Override
    public void insertCoupon(long orderId, AppliedCoupon coupon) {
        Order order = orders.get(orderId);
        List<AppliedCoupon> coupons = new ArrayList<>(order.coupons());
        coupons.add(coupon);
        orders.put(orderId, copy(order, orderId, order.state(), coupons, order.lines()));
    }

    @Override
    public void insertLine(long orderId, OrderLine line) {
        Order order = orders.get(orderId);
        List<OrderLine> lines = new ArrayList<>(order.lines());
        lines.add(line);
        orders.put(orderId, copy(order, orderId, order.state(), order.coupons(), lines));
    }

    @Override
    public Optional<Order> findById(long id) {
        return Optional.ofNullable(orders.get(id));
    }

    @Override
    public int countByCoupon(CouponCode couponCode) {
        return (int) orders.values().stream().filter(order -> uses(order, couponCode)).count();
    }

    @Override
    public int countByCustomerAndCoupon(String customer, CouponCode couponCode) {
        return (int) orders.values().stream().filter(order -> order.customer().equals(customer) && uses(order, couponCode)).count();
    }

    @Override
    public void updateState(long id, OrderState state) {
        Order order = orders.get(id);
        orders.put(id, copy(order, id, state, order.coupons(), order.lines()));
    }

    // Chỉ để test kiểm tra có những đơn nào
    public List<Order> findAll() {
        return List.copyOf(orders.values());
    }

    private static boolean uses(Order order, CouponCode couponCode) {
        return !order.state().equals(new CancelledState()) && order.coupons().stream().anyMatch(coupon -> coupon.code().equals(couponCode));
    }

    private static Order copy(Order order, long id, OrderState state, List<AppliedCoupon> coupons, List<OrderLine> lines) {
        return new Order(id, order.customer(), state, coupons, order.paymentGateway(), order.shippingMethod(), order.price(), order.createdOn(), lines);
    }
}
