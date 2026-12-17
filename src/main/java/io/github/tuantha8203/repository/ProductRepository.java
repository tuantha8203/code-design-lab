package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ProductRepository {

    private final Database database;

    public ProductRepository(Database database) {
        this.database = database;
    }

    public void insert(Product product) {
        String sql = "INSERT INTO products (sku, name, price, stock) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product.getSku());
            statement.setString(2, product.getName());
            statement.setLong(3, product.getPrice());
            statement.setInt(4, product.getStock());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Product findBySku(String sku) {
        String sql = "SELECT sku, name, price, stock FROM products WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sku);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return null;
                }
                return new Product(row.getString("sku"), row.getString("name"), row.getLong("price"), row.getInt("stock"));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void reduceStock(String sku, int quantity) {
        String sql = "UPDATE products SET stock = stock - ? WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, quantity);
            statement.setString(2, sku);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CR7: cộng lại kho khi huỷ đơn
    public void increaseStock(String sku, int quantity) {
        String sql = "UPDATE products SET stock = stock + ? WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, quantity);
            statement.setString(2, sku);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}