package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class OrderRepository {

    private final Database database;

    public OrderRepository(Database database) {
        this.database = database;
    }

    // trả về id do database sinh ra
    public long insert(Order order) {
        String sql = "INSERT INTO orders (customer, status, coupon_code, subtotal, discount, shipping, total, created_on) " + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, order.getCustomer());
            statement.setString(2, order.getStatus());
            statement.setString(3, order.getCouponCode());
            statement.setLong(4, order.getSubtotal());
            statement.setLong(5, order.getDiscount());
            statement.setLong(6, order.getShipping());
            statement.setLong(7, order.getTotal());
            statement.setObject(8, order.getCreatedOn());
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getLong("id");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void insertLine(OrderLine line) {
        String sql = "INSERT INTO order_lines (order_id, sku, quantity, unit_price) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, line.getOrderId());
            statement.setString(2, line.getSku());
            statement.setInt(3, line.getQuantity());
            statement.setLong(4, line.getUnitPrice());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Order findById(long id) {
        String sql = "SELECT id, customer, status, coupon_code, subtotal, discount, shipping, total, created_on " + "FROM orders WHERE id = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return null;
                }
                return new Order(row.getLong("id"), row.getString("customer"), row.getString("status"), row.getString("coupon_code"), row.getLong("subtotal"), row.getLong("discount"), row.getLong("shipping"), row.getLong("total"), row.getObject("created_on", LocalDate.class));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Đếm số lượng mã giảm đã sử dụng
    public int countByCoupon(String couponCode) {
        String sql = "SELECT COUNT(*) FROM orders WHERE coupon_code = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, couponCode);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Kiểm tra xem là customer này đã sài coupon này hay chưa. Bằng cách đếm nếu > 0 thì sài rồi
    public int countByCustomerAndCoupon(String customer, String couponCode) {
        String sql = "SELECT COUNT(*) FROM orders WHERE customer = ? AND coupon_code = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, couponCode);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateStatus(long id, String status) {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
