package io.github.tuantha8203.infra;

import io.github.tuantha8203.repository.CustomerRepository;
import io.github.tuantha8203.repository.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JdbcCustomerRepository implements CustomerRepository {

    private final Database database;

    public JdbcCustomerRepository(Database database) {
        this.database = database;
    }

    @Override
    public void setBlocked(String customer, boolean blocked) {
        String sql = "INSERT INTO customers (name, blocked) VALUES (?, ?) ON CONFLICT (name) DO UPDATE SET blocked = EXCLUDED.blocked";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setBoolean(2, blocked);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public boolean isBlocked(String customer) {
        String sql = "SELECT blocked FROM customers WHERE name = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() && row.getBoolean("blocked");
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public void addPoints(String customer, long points) {
        String sql = "INSERT INTO customers (name, points) VALUES (?, ?) ON CONFLICT (name) DO UPDATE SET points = customers.points + EXCLUDED.points";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            statement.setLong(2, points);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public long findPoints(String customer) {
        String sql = "SELECT points FROM customers WHERE name = ?";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? row.getLong("points") : 0;
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }
}
