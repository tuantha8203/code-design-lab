package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.CartItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CartRepository {

    private final Database database;

    public CartRepository(Database database) {
        this.database = database;
    }

    // Tìm số lượng của 1 sản phẩm trong giỏ hàng của 1 customer
    public int findQuantity(String customer, String sku) {
        String sql = "SELECT quantity FROM cart_items WHERE customer = ? AND sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, sku);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return 0;
                }
                return row.getInt("quantity");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Danh sách các sản phẩm của 1 customer, hay nói rõ hơn là giỏ hàng của 1 customer
    public List<CartItem> findByCustomer(String customer) {
        String sql = "SELECT customer, sku, quantity FROM cart_items WHERE customer = ? ORDER BY sku";
        List<CartItem> items = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    items.add(new CartItem(row.getString("customer"), row.getString("sku"), row.getInt("quantity")));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return items;
    }

    // Xóa 1 sản phẩm trong giỏ hàng của customer
    public void delete(String customer, String sku) {
        String sql = "DELETE FROM cart_items WHERE customer = ? AND sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, sku);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Xóa giỏ hàng của 1 customer sau khi mà nó thanh toán cả giỏ hàng
    // CR10: xoá luôn phương thức giao đã chọn, để giỏ sau quay về STANDARD
    public void deleteByCustomer(String customer) {
        String sql = "DELETE FROM cart_items WHERE customer = ?";
        String sqlShipping = "DELETE FROM cart_shipping_methods WHERE customer = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql); PreparedStatement shippingStatement = connection.prepareStatement(sqlShipping)) {
            statement.setString(1, customer);
            statement.executeUpdate();
            shippingStatement.setString(1, customer);
            shippingStatement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Thêm sản phẩm vào giỏ hàng của customer
    public void addQuantity(String customer, String sku, int quantity) {
        // Nếu như sản phẩm đã có trong giỏ hàng, thì sẽ tăng quantity lên
        String sql = "INSERT INTO cart_items (customer, sku, quantity) VALUES (?, ?, ?) ON CONFLICT (customer, sku) DO UPDATE SET quantity = cart_items.quantity + EXCLUDED.quantity";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, sku);
            statement.setInt(3, quantity);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CR10: phương thức giao đã chọn cho giỏ; chưa chọn thì là STANDARD
    public String findShippingMethod(String customer) {
        String sql = "SELECT shipping_method FROM cart_shipping_methods WHERE customer = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return "STANDARD";
                }
                return row.getString("shipping_method");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CR10: chọn phương thức giao cho giỏ; chọn lại thì ghi đè
    public void setShippingMethod(String customer, String method) {
        String sql = "INSERT INTO cart_shipping_methods (customer, shipping_method) VALUES (?, ?) " + "ON CONFLICT (customer) DO UPDATE SET shipping_method = EXCLUDED.shipping_method";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, method);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
