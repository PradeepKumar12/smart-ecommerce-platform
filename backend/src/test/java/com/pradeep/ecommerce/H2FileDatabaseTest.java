package com.pradeep.ecommerce;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Objects;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.ClassPathResource;

class H2FileDatabaseTest {

    @TempDir
    Path directory;

    @Test
    void migrationsRunInMysqlModeAndDataSurvivesReconnection() throws Exception {
        MutablePropertySources sources = new MutablePropertySources();
        sources.addFirst(Objects.requireNonNull(new YamlPropertySourceLoader()
                .load("dev", new ClassPathResource("application-dev.yml")).get(0)));
        String defaultUrl = new PropertySourcesPropertyResolver(sources).getRequiredProperty("spring.datasource.url");
        assertTrue(defaultUrl.startsWith("jdbc:h2:file:./data/ecommerce;"));
        assertTrue(defaultUrl.contains(";MODE=MySQL"));
        String url = defaultUrl.replace("./data/ecommerce", directory.resolve("ecommerce").toString());
        Flyway.configure().dataSource(url, "sa", "").load().migrate();

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO products "
                    + "(name, price, stock_quantity, created_at, updated_at) "
                    + "VALUES ('Persistence test', 1.00, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        }

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT COUNT(*) FROM products WHERE name = 'Persistence test'")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }
}
