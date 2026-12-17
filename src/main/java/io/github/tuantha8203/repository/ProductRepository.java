package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class ProductRepository {

    private final Database database;

    // CR8: cache sản phẩm đã đọc; mọi hàm ghi phải xoá SKU tương ứng khỏi cache
    private final Map<String, Product> cache = new HashMap<>();
    // CR8: số câu SELECT thật sự chạy vào bảng products
    private int queryCount = 0;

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
            cache.remove(product.getSku());
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Product findBySku(String sku) {
        // CR8: có trong cache thì không đọc database
        Product cached = cache.get(sku);
        if (cached != null) {
            return cached;
        }

        // CR11: đọc thêm max_per_order
        String sql = "SELECT sku, name, price, stock, max_per_order FROM products WHERE sku = ?";
        queryCount++;
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sku);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    // không cache sản phẩm không tồn tại
                    return null;
                }
                Product product = new Product(row.getString("sku"), row.getString("name"), row.getLong("price"), row.getInt("stock"));
                product.setMaxPerOrder(row.getInt("max_per_order"));
                cache.put(sku, product);
                return product;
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
            cache.remove(sku);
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
            cache.remove(sku);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CR11: đặt giới hạn số lượng mỗi đơn; như mọi hàm ghi khác, phải xoá cache
    public void updateMaxPerOrder(String sku, int maxPerOrder) {
        String sql = "UPDATE products SET max_per_order = ? WHERE sku = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, maxPerOrder);
            statement.setString(2, sku);
            statement.executeUpdate();
            cache.remove(sku);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CR8
    public int getQueryCount() {
        return queryCount;
    }

    // CR8
    public void resetQueryCount() {
        queryCount = 0;
    }
}