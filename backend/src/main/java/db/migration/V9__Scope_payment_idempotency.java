package db.migration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V9__Scope_payment_idempotency extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        String database = connection.getMetaData().getDatabaseProductName();
        String lookup;
        String drop;
        if ("H2".equals(database)) {
            lookup = "SELECT tc.CONSTRAINT_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc "
                    + "JOIN INFORMATION_SCHEMA.KEY_COLUMN_USAGE k ON "
                    + "tc.CONSTRAINT_CATALOG = k.CONSTRAINT_CATALOG AND "
                    + "tc.CONSTRAINT_SCHEMA = k.CONSTRAINT_SCHEMA AND "
                    + "tc.CONSTRAINT_NAME = k.CONSTRAINT_NAME "
                    + "WHERE tc.TABLE_SCHEMA = ? AND UPPER(tc.TABLE_NAME) = 'PAYMENTS' "
                    + "AND tc.CONSTRAINT_TYPE = 'UNIQUE' "
                    + "GROUP BY tc.CONSTRAINT_NAME "
                    + "HAVING COUNT(*) = 1 AND MAX(UPPER(k.COLUMN_NAME)) = 'IDEMPOTENCY_KEY'";
            drop = "ALTER TABLE payments DROP CONSTRAINT ";
        } else if ("MySQL".equals(database) || "MariaDB".equals(database)) {
            lookup = "SELECT INDEX_NAME FROM INFORMATION_SCHEMA.STATISTICS "
                    + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'payments' "
                    + "AND NON_UNIQUE = 0 AND INDEX_NAME <> 'PRIMARY' "
                    + "GROUP BY INDEX_NAME "
                    + "HAVING COUNT(*) = 1 AND MAX(LOWER(COLUMN_NAME)) = 'idempotency_key'";
            drop = "ALTER TABLE payments DROP INDEX ";
        } else {
            throw new SQLException("Unsupported database for payment idempotency migration: " + database);
        }

        String schema = "H2".equals(database) ? connection.getSchema() : connection.getCatalog();
        String name;
        try (PreparedStatement query = connection.prepareStatement(lookup)) {
            query.setString(1, schema);
            try (ResultSet results = query.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Existing payment idempotency constraint not found");
                }
                name = results.getString(1);
                if (results.next()) {
                    throw new SQLException("Multiple payment idempotency constraints found");
                }
            }
        }
        String quote = connection.getMetaData().getIdentifierQuoteString().trim();
        if (quote.isEmpty()) {
            throw new SQLException("Database does not support quoted identifiers");
        }
        String quotedName = quote + name.replace(quote, quote + quote) + quote;
        try (Statement statement = connection.createStatement()) {
            statement.execute(drop + quotedName);
            statement.execute("ALTER TABLE payments ADD CONSTRAINT uk_payments_order_key "
                    + "UNIQUE (order_id, idempotency_key)");
            statement.execute("ALTER TABLE payments ADD COLUMN failure_reason VARCHAR(255)");
        }
    }
}
