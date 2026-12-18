package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.AppliedCoupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.CouponReport;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.OrderStatus;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.ProductSales;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.Revenue;
import io.github.tuantha8203.model.ShippingMethods;
import io.github.tuantha8203.repository.CouponUsage;
import io.github.tuantha8203.repository.OrderHistory;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ReportQueries;
import io.github.tuantha8203.repository.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcOrderRepository implements OrderRepository, CouponUsage, OrderHistory, ReportQueries {

    // Đơn đã hủy thì không tính vào lượt dùng mã, số đơn của khách, và các báo cáo
    private static final String NOT_CANCELLED = "orders.status <> '" + OrderStatus.CANCELLED + "'";

    private final Database database;

    public JdbcOrderRepository(Database database) {
        this.database = database;
    }

    // trả về id do database sinh ra
    @Override
    public long insert(Order order) {
        String sql = "INSERT INTO orders (customer, status, subtotal, discount, shipping, total, created_on, shipping_method, payment_gateway) " + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, order.customer());
            statement.setString(2, order.status().name());
            statement.setLong(3, order.price().subtotal().amount());
            statement.setLong(4, order.price().discount().amount());
            statement.setLong(5, order.price().shipping().amount());
            statement.setLong(6, order.price().total().amount());
            statement.setObject(7, order.createdOn());
            statement.setString(8, order.shippingMethod().name());
            statement.setString(9, order.paymentGateway());
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getLong("id");
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void insertCoupon(long orderId, AppliedCoupon coupon) {
        String sql = "INSERT INTO order_coupons (order_id, coupon_code, discount) VALUES (?, ?, ?)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orderId);
            statement.setString(2, coupon.code().value());
            statement.setLong(3, coupon.discount().amount());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void insertLine(long orderId, OrderLine line) {
        String sql = "INSERT INTO order_lines (order_id, sku, quantity, unit_price) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orderId);
            statement.setString(2, line.sku());
            statement.setInt(3, line.quantity().value());
            statement.setLong(4, line.unitPrice().amount());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public Optional<Order> findById(long id) {
        List<OrderLine> lines = this.findLines(id);

        String sql = "SELECT id, customer, status, subtotal, discount, shipping, total, created_on, shipping_method, payment_gateway " + "FROM orders WHERE id = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Order(row.getLong("id"), row.getString("customer"), OrderStatus.valueOf(row.getString("status")), findCoupons(row.getLong("id")), row.getString("payment_gateway"), ShippingMethods.byName(row.getString("shipping_method")), toPrice(row), row.getObject("created_on", LocalDate.class), lines));
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    private static PriceBreakdown toPrice(ResultSet row) throws SQLException {
        return new PriceBreakdown(new Money(row.getLong("subtotal")), new Money(row.getLong("discount")), new Money(row.getLong("shipping")));
    }

    private List<AppliedCoupon> findCoupons(long orderId) {
        String sql = "SELECT coupon_code, discount FROM order_coupons WHERE order_id = ? ORDER BY coupon_code";
        List<AppliedCoupon> rows = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orderId);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    rows.add(new AppliedCoupon(new CouponCode(row.getString("coupon_code")), new Money(row.getLong("discount"))));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return rows;
    }

    private List<OrderLine> findLines(long orderId) {
        String sql = "SELECT sku, quantity, unit_price FROM order_lines WHERE order_id = ? ORDER BY sku";
        List<OrderLine> rows = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orderId);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    rows.add(new OrderLine(row.getString("sku"), new Quantity(row.getInt("quantity")), new Money(row.getLong("unit_price"))));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return rows;
    }

    // Đếm số lượng mã giảm đã sử dụng
    @Override
    public int countByCoupon(CouponCode couponCode) {
        String sql = "SELECT COUNT(*) FROM order_coupons JOIN orders ON orders.id = order_coupons.order_id " + "WHERE order_coupons.coupon_code = ? AND " + NOT_CANCELLED;
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, couponCode.value());
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    // Kiểm tra xem là customer này đã sài coupon này hay chưa. Bằng cách đếm nếu > 0 thì sài rồi
    @Override
    public int countByCustomerAndCoupon(String customer, CouponCode couponCode) {
        String sql = "SELECT COUNT(*) FROM order_coupons JOIN orders ON orders.id = order_coupons.order_id " + "WHERE orders.customer = ? AND order_coupons.coupon_code = ? AND " + NOT_CANCELLED;
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, couponCode.value());
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public int countByCustomer(String customer) {
        String sql = "SELECT COUNT(*) FROM orders WHERE customer = ? AND " + NOT_CANCELLED;
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void updateStatus(long id, OrderStatus status) {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public Revenue sumRevenueOn(LocalDate date) {
        String sql = "SELECT COUNT(*), COALESCE(SUM(total), 0) FROM orders WHERE created_on = ? AND " + NOT_CANCELLED;
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, date);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return new Revenue(row.getLong(1), new Money(row.getLong(2)));
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public List<ProductSales> topProducts(int limit) {
        String sql = "SELECT sku, SUM(quantity) AS qty FROM order_lines JOIN orders ON orders.id = order_lines.order_id " + "WHERE " + NOT_CANCELLED + " GROUP BY sku ORDER BY qty DESC, sku LIMIT ?";
        List<ProductSales> rows = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    rows.add(new ProductSales(row.getString("sku"), row.getLong("qty")));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return rows;
    }

    @Override
    public List<CouponReport> discountsByCoupon() {
        String sql = "SELECT order_coupons.coupon_code, COUNT(*) AS uses, SUM(order_coupons.discount) AS total_discount " + "FROM order_coupons JOIN orders ON orders.id = order_coupons.order_id " + "WHERE " + NOT_CANCELLED + " GROUP BY order_coupons.coupon_code ORDER BY order_coupons.coupon_code";
        List<CouponReport> rows = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    rows.add(new CouponReport(new CouponCode(row.getString("coupon_code")), row.getLong("uses"), new Money(row.getLong("total_discount"))));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return rows;
    }

    @Override
    public List<Order> findAll() {
        String sql = "SELECT id, customer, status, subtotal, discount, shipping, total, created_on, shipping_method, payment_gateway " + "FROM orders ORDER BY id";
        List<Order> orders = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    List<OrderLine> lines = this.findLines(row.getLong("id"));
                    orders.add(new Order(row.getLong("id"), row.getString("customer"), OrderStatus.valueOf(row.getString("status")), findCoupons(row.getLong("id")), row.getString("payment_gateway"), ShippingMethods.byName(row.getString("shipping_method")), toPrice(row), row.getObject("created_on", LocalDate.class), lines));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return orders;
    }
}
