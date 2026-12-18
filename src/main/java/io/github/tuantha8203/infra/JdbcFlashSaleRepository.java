package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.FlashSale;
import io.github.tuantha8203.model.PriceCut;
import io.github.tuantha8203.repository.FlashSaleRepository;
import io.github.tuantha8203.repository.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class JdbcFlashSaleRepository implements FlashSaleRepository {

    private final Database database;

    public JdbcFlashSaleRepository(Database database) {
        this.database = database;
    }

    @Override
    public void insertAll(List<FlashSale> sales) {
        String sql = "INSERT INTO flash_sales (sku, percent, starts_at, ends_at) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            // Đóng connection mà chưa commit thì database bỏ mọi thay đổi
            connection.setAutoCommit(false);
            for (FlashSale sale : sales) {
                statement.setString(1, sale.sku());
                statement.setInt(2, sale.cut().percent());
                statement.setObject(3, sale.from());
                statement.setObject(4, sale.to());
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public List<FlashSale> findBySku(String sku) {
        String sql = "SELECT percent, starts_at, ends_at FROM flash_sales WHERE sku = ? ORDER BY id";
        List<FlashSale> sales = new ArrayList<>();
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sku);
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    sales.add(new FlashSale(sku, new PriceCut(row.getInt("percent")),
                            row.getObject("starts_at", LocalDateTime.class), row.getObject("ends_at", LocalDateTime.class)));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
        return sales;
    }
}
