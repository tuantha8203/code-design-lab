package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CustomerRepository {

    private final Database database;

    public CustomerRepository(Database database) {
        this.database = database;
    }

    public Customer findByName(String name) {
        String sql = "SELECT name, points FROM customers WHERE name = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return null;
                }
                return new Customer(row.getString("name"), row.getLong("points"));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // cộng dồn điểm; khách chưa có dòng nào thì tự tạo
    public void addPoints(String name, long points) {
        String sql = "INSERT INTO customers (name, points) VALUES (?, ?) " + "ON CONFLICT (name) DO UPDATE SET points = customers.points + EXCLUDED.points";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setLong(2, points);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CR11: khoá / mở khoá; khách chưa có dòng thì tạo mới với 0 điểm, có rồi thì giữ nguyên điểm
    public void setBlocked(String name, boolean blocked) {
        String sql = "INSERT INTO customers (name, points, blocked) VALUES (?, 0, ?) " + "ON CONFLICT (name) DO UPDATE SET blocked = EXCLUDED.blocked";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setBoolean(2, blocked);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // CR11: khách chưa có dòng thì coi như không bị khoá
    public boolean isBlocked(String name) {
        String sql = "SELECT blocked FROM customers WHERE name = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return false;
                }
                return row.getBoolean("blocked");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
