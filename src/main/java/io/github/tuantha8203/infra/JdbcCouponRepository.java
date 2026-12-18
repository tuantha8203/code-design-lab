package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.RepositoryException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

public class JdbcCouponRepository implements CouponRepository {

    private final Database database;

    public JdbcCouponRepository(Database database) {
        this.database = database;
    }

    @Override
    public void insert(Coupon coupon) {
        String sql = "INSERT INTO coupons (code, type, value, max_discount, expires_on, min_order, max_uses) " + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, coupon.getCode().value());
            statement.setString(2, coupon.getType());
            statement.setLong(3, coupon.getValue());
            statement.setLong(4, coupon.getMaxDiscount().amount());
            statement.setObject(5, coupon.getExpiresOn());
            statement.setLong(6, coupon.getMinOrder().amount());
            statement.setInt(7, coupon.getMaxUses());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }

    @Override
    public Optional<Coupon> findByCode(CouponCode code) {
        String sql = "SELECT code, type, value, max_discount, expires_on, min_order, max_uses "
                + "FROM coupons WHERE code = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code.value());
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Coupon(
                        new CouponCode(row.getString("code")),
                        row.getString("type"),
                        row.getLong("value"),
                        new Money(row.getLong("max_discount")),
                        row.getObject("expires_on", LocalDate.class),
                        new Money(row.getLong("min_order")),
                        row.getInt("max_uses")));
            }
        } catch (SQLException e) {
            throw new RepositoryException(e);
        }
    }
}
