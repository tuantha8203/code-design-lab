package io.github.tuantha8203.repository;

import org.flywaydb.core.Flyway;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {

    private final String url;

    public Database(String url) {
        this.url = url;
    }

    public void migrate() {
        Flyway.configure().dataSource(url, null, null).load().migrate();
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }
}