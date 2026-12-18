package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcCartRepository implements CartRepository {

    private final Database database;

    public JdbcCartRepository(Database database) {
        this.database = database;
    }

    // Tìm số lượng của 1 sản phẩm trong giỏ hàng của 1 customer
    // Trả về int chứ không phải Quantity, vì 0 nghĩa là chưa có trong giỏ
    @Override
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
            throw new RepositoryException(e);
        }
    }

    // Danh sách các sản phẩm của 1 customer, hay nói rõ hơn là giỏ hàng của 1 customer
    @Override
    public List<CartItem> findByCustomer(String customer) {
        String sql = "SELECT customer, sku, quantity FROM cart_items WHERE customer = ? ORDER BY sku";
        List<CartItem> items = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    items.add(new CartItem(row.getString("customer"), row.getString("sku"), new Quantity(row.getInt("quantity"))));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return items;
    }

    // Xóa 1 sản phẩm trong giỏ hàng của customer
    @Override
    public void delete(String customer, String sku) {
        String sql = "DELETE FROM cart_items WHERE customer = ? AND sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, sku);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    // Xóa giỏ hàng của 1 customer sau khi mà nó thanh toán cả giỏ hàng
    @Override
    public void deleteByCustomer(String customer) {
        String sql = "DELETE FROM cart_items WHERE customer = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    // Thêm sản phẩm vào giỏ hàng của customer
    @Override
    public void addQuantity(String customer, String sku, Quantity quantity) {
        // Nếu như sản phẩm đã có trong giỏ hàng, thì sẽ tăng quantity lên
        String sql = "INSERT INTO cart_items (customer, sku, quantity) VALUES (?, ?, ?) ON CONFLICT (customer, sku) DO UPDATE SET quantity = cart_items.quantity + EXCLUDED.quantity";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setString(2, sku);
            statement.setInt(3, quantity.value());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }
}
