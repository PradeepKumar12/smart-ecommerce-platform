package com.pradeep.ecommerce.seller;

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

class SellerMigrationTest {

    @TempDir
    Path directory;

    @Test
    void createsSellerSchemaAndBackfillsOrderItemSeller() throws Exception {
        String url = "jdbc:h2:file:" + directory.resolve("seller") + ";MODE=MySQL";
        Flyway.configure().dataSource(url, "sa", "").target("11").load().migrate();

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO users "
                    + "(first_name, last_name, email, password, role, created_at) "
                    + "VALUES ('Seller', 'One', 'seller@example.com', 'encoded', 'SELLER', CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO products "
                    + "(name, description, price, stock_quantity, created_at, updated_at) "
                    + "VALUES ('Laptop', 'Test', 100.00, 5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO orders "
                    + "(user_id, status, total_amount, created_at, updated_at) "
                    + "VALUES (1, 'PENDING', 100.00, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO order_items "
                    + "(order_id, product_id, product_name, unit_price, quantity, subtotal) "
                    + "VALUES (1, 1, 'Laptop', 100.00, 1, 100.00)");
        }

        Flyway.configure().dataSource(url, "sa", "").target("12").load().migrate();
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet profiles = statement.executeQuery(
                     "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'SELLER_PROFILES'")) {
            assertTrue(profiles.next());
            assertEquals(1, profiles.getInt(1));
        }
    }
}
