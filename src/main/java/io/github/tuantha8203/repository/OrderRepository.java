package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

    public void insertCoupon(long orderId, String couponCode, long discount) {
        String sql = "INSERT INTO order_coupons (order_id, coupon_code, discount) VALUES (?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orderId);
            statement.setString(2, couponCode);
            statement.setLong(3, discount);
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
        String sql = "SELECT COUNT(*) FROM order_coupons WHERE coupon_code = ?";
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
        String sql = "SELECT COUNT(*) FROM order_coupons oc "
                + "JOIN orders o ON o.id = oc.order_id "
                + "WHERE o.customer = ? AND oc.coupon_code = ?";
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
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // trả về {số đơn, tổng tiền}
    public long[] sumRevenueOn(LocalDate date) {
        String sql = "SELECT COUNT(*), COALESCE(SUM(total), 0) FROM orders WHERE created_on = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, date);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return new long[]{row.getLong(1), row.getLong(2)};
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // mỗi phần tử là {sku, tổng số lượng}
    public List<String[]> topProducts(int limit) {
        String sql = "SELECT sku, SUM(quantity) AS qty FROM order_lines "
                + "GROUP BY sku ORDER BY qty DESC, sku LIMIT ?";
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    rows.add(new String[]{row.getString("sku"), String.valueOf(row.getLong("qty"))});
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return rows;
    }

    // mỗi phần tử là {mã, số lượt, tổng tiền giảm}
    public List<String[]> discountsByCoupon() {
        String sql = "SELECT coupon_code, COUNT(*) AS uses, SUM(discount) AS total_discount "
                + "FROM order_coupons "
                + "GROUP BY coupon_code ORDER BY coupon_code";
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    rows.add(new String[]{
                            row.getString("coupon_code"),
                            String.valueOf(row.getLong("uses")),
                            String.valueOf(row.getLong("total_discount"))});
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return rows;
    }

    public List<Order> findAll() {
        String sql = "SELECT id, customer, status, coupon_code, subtotal, discount, shipping, total, created_on "
                + "FROM orders ORDER BY id";
        List<Order> orders = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    orders.add(new Order(
                            row.getLong("id"),
                            row.getString("customer"),
                            row.getString("status"),
                            row.getString("coupon_code"),
                            row.getLong("subtotal"),
                            row.getLong("discount"),
                            row.getLong("shipping"),
                            row.getLong("total"),
                            row.getObject("created_on", LocalDate.class)));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return orders;
    }
}
