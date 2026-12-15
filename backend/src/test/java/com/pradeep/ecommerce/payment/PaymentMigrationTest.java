package com.pradeep.ecommerce.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PaymentMigrationTest {

    @TempDir
    Path directory;

    @Test
    void upgradesExistingPaymentsWithoutLosingDataAndScopesKeysToOrders() throws Exception {
        String url = "jdbc:h2:file:" + directory.resolve("payments") + ";MODE=MySQL";
        Flyway.configure().dataSource(url, "sa", "").target("8").load().migrate();

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO users (id, first_name, last_name, email, password, role, created_at) "
                    + "VALUES (1, 'Test', 'User', 'test@example.com', 'encoded', 'CUSTOMER', CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO orders (id, user_id, status, total_amount, created_at, updated_at) "
                    + "VALUES (1, 1, 'PENDING', 25.50, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP), "
                    + "(2, 1, 'PENDING', 25.50, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO payments (order_id, idempotency_key, operation, amount, status, "
                    + "created_at, updated_at) VALUES (1, 'shared-key', 'INITIATE', 25.50, 'FAILED', "
                    + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        }

        Flyway flyway = Flyway.configure().dataSource(url, "sa", "").load();
        flyway.migrate();
        flyway.validate();

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            try (ResultSet result = statement.executeQuery(
                    "SELECT order_id, status, amount, failure_reason FROM payments WHERE idempotency_key = 'shared-key'")) {
                assertTrue(result.next());
                assertEquals(1L, result.getLong("order_id"));
                assertEquals("FAILED", result.getString("status"));
                assertEquals("25.50", result.getBigDecimal("amount").toPlainString());
                assertNull(result.getString("failure_reason"));
            }
            String insert = "INSERT INTO payments (order_id, idempotency_key, operation, amount, status, "
                    + "created_at, updated_at) VALUES (%d, 'shared-key', 'INITIATE', 25.50, 'FAILED', "
                    + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";
            assertEquals(1, statement.executeUpdate(String.format(insert, 2)));
            assertThrows(SQLException.class, () -> statement.executeUpdate(String.format(insert, 1)));
        }
    }
}
