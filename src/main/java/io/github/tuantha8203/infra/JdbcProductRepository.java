package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.ProductRepository;
import io.github.tuantha8203.repository.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcProductRepository implements ProductRepository {

    private final Database database;

    public JdbcProductRepository(Database database) {
        this.database = database;
    }

    @Override
    public void insert(Product product) {
        String sql = "INSERT INTO products (sku, name, price, stock) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product.getSku());
            statement.setString(2, product.getName());
            statement.setLong(3, product.getPrice().amount());
            statement.setInt(4, product.getStock());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        String sql = "SELECT sku, name, price, stock, max_per_order FROM products WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sku);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Product(row.getString("sku"), row.getString("name"), new Money(row.getLong("price")), row.getInt("stock"), row.getInt("max_per_order")));
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void reduceStock(String sku, int quantity) {
        String sql = "UPDATE products SET stock = stock - ? WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, quantity);
            statement.setString(2, sku);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void increaseStock(String sku, int quantity) {
        String sql = "UPDATE products SET stock = stock + ? WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, quantity);
            statement.setString(2, sku);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void updateMaxPerOrder(String sku, int maxPerOrder) {
        String sql = "UPDATE products SET max_per_order = ? WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, maxPerOrder);
            statement.setString(2, sku);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void updatePrices(Map<String, Money> prices) {
        String sql = "UPDATE products SET price = ? WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            // Đóng connection mà chưa commit thì database bỏ mọi thay đổi, nên lỗi giữa chừng không để lại nửa lô
            connection.setAutoCommit(false);
            for (Map.Entry<String, Money> entry : prices.entrySet()) {
                statement.setLong(1, entry.getValue().amount());
                statement.setString(2, entry.getKey());
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public List<String> findAllSkus() {
        String sql = "SELECT sku FROM products ORDER BY sku";
        List<String> skus = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet row = statement.executeQuery()) {
            while (row.next()) {
                skus.add(row.getString("sku"));
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return skus;
    }
}
