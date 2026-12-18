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
}
