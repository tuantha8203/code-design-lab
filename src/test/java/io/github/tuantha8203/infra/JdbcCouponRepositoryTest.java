package io.github.tuantha8203.infra;

import io.github.tuantha8203.config.AppConfig;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.CouponRepositoryContract;
import org.junit.jupiter.api.BeforeEach;

import java.sql.Connection;
import java.sql.Statement;

// Cần PostgreSQL. Dùng schema riêng là contract
class JdbcCouponRepositoryTest extends CouponRepositoryContract {

    private final Database database = new Database(AppConfig.dbUrl() + "&currentSchema=contract");

    @BeforeEach
    void recreateSchema() throws Exception {
        try (Connection connection = database.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS contract CASCADE");
            statement.execute("CREATE SCHEMA contract");
        }
        database.migrate();
    }

    @Override
    protected CouponRepository emptyRepository() {
        return new JdbcCouponRepository(database);
    }
}
