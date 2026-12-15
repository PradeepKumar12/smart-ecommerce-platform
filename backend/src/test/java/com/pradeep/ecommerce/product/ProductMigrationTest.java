package com.pradeep.ecommerce.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import db.migration.V7__Expand_product_fields;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.migration.Context;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProductMigrationTest {

    @TempDir
    Path directory;

    @Test
    void mysqlUsesModifyColumnStatements() throws Exception {
        Context context = mock(Context.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        Statement statement = mock(Statement.class);
        when(context.getConnection()).thenReturn(connection);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getDatabaseProductName()).thenReturn("MySQL");
        when(connection.createStatement()).thenReturn(statement);

        new V7__Expand_product_fields().migrate(context);

        verify(statement).execute("ALTER TABLE products MODIFY COLUMN name VARCHAR(150) NOT NULL");
        verify(statement).execute("ALTER TABLE products MODIFY COLUMN description VARCHAR(1000)");
        verify(statement).execute("ALTER TABLE order_items MODIFY COLUMN product_name VARCHAR(150) NOT NULL");
        verify(statement).close();
    }

    @Test
    void upgradePreservesExistingZeroPriceProducts() throws Exception {
        String url = "jdbc:h2:file:" + directory.resolve("products");
        Flyway.configure().dataSource(url, "sa", "").target("6").load().migrate();
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO products "
                    + "(name, price, stock_quantity, created_at, updated_at) "
                    + "VALUES ('X', 0, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        }

        Flyway.configure().dataSource(url, "sa", "").load().migrate();
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT name, price FROM products")) {
            assertTrue(result.next());
            assertEquals("X", result.getString("name"));
            assertEquals(0, result.getBigDecimal("price").signum());
        }
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT quantity_change, reason, order_id FROM inventory_movements")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt("quantity_change"));
            assertEquals("OPENING_BALANCE", result.getString("reason"));
            assertNull(result.getObject("order_id"));
        }
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             ResultSet indexes = connection.getMetaData().getIndexInfo(null, null, "PRODUCTS", false, false)) {
            List<String> columns = new ArrayList<>();
            while (indexes.next()) {
                if ("IDX_PRODUCTS_PRICE_NAME".equalsIgnoreCase(indexes.getString("INDEX_NAME"))) {
                    columns.add(indexes.getString("COLUMN_NAME"));
                }
            }
            assertEquals(Arrays.asList("PRICE", "NAME"), columns);
        }
    }
}
