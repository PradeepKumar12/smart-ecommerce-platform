package db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V7__Expand_product_fields extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        String database = connection.getMetaData().getDatabaseProductName();
        if (!"H2".equals(database) && !"MySQL".equals(database) && !"MariaDB".equals(database)) {
            throw new SQLException("Unsupported database for product field migration: " + database);
        }

        try (Statement statement = connection.createStatement()) {
            if ("H2".equals(database)) {
                statement.execute("ALTER TABLE products ALTER COLUMN name VARCHAR(150) NOT NULL");
                statement.execute("ALTER TABLE products ALTER COLUMN description VARCHAR(1000)");
                statement.execute("ALTER TABLE order_items ALTER COLUMN product_name VARCHAR(150) NOT NULL");
            } else {
                statement.execute("ALTER TABLE products MODIFY COLUMN name VARCHAR(150) NOT NULL");
                statement.execute("ALTER TABLE products MODIFY COLUMN description VARCHAR(1000)");
                statement.execute("ALTER TABLE order_items MODIFY COLUMN product_name VARCHAR(150) NOT NULL");
            }
        }
    }
}
