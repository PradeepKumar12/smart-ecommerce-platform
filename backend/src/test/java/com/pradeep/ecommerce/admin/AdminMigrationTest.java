package com.pradeep.ecommerce.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AdminMigrationTest {

    @TempDir
    Path directory;

    @Test
    void addsEnabledActiveAndAuditColumnsWithoutLosingData() throws Exception {
        String url = "jdbc:h2:file:" + directory.resolve("admin") + ";MODE=MySQL";
        Flyway.configure().dataSource(url, "sa", "").target("12").load().migrate();

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO users "
                    + "(first_name, last_name, email, password, role, created_at) "
                    + "VALUES ('Test', 'User', 'test@example.com', 'encoded', 'CUSTOMER', CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO products "
                    + "(name, description, price, stock_quantity, created_at, updated_at) "
                    + "VALUES ('Legacy', 'Existing', 10.00, 3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        }

        Flyway.configure().dataSource(url, "sa", "").target("13").load().migrate();

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT u.enabled AS user_enabled, p.active AS product_active "
                             + "FROM users u CROSS JOIN products p "
                             + "WHERE u.email = 'test@example.com' AND p.name = 'Legacy'")) {
            assertTrue(result.next());
            assertTrue(result.getBoolean("user_enabled"));
            assertTrue(result.getBoolean("product_active"));
        }

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
                             + "WHERE TABLE_NAME = 'ADMIN_AUDIT_LOGS'")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }
}
