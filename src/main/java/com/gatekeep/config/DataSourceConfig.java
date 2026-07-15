package com.gatekeep.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * Builds the application DataSource.
 *
 * If DATABASE_URL is set (e.g. postgresql://user:pass@host:5432/dbname) a PostgreSQL
 * pool is created from it. Otherwise a SQLite file at SQLITE_PATH is used, matching the
 * README's documented default.
 *
 * The Hibernate dialect is set explicitly (rather than left to JDBC-metadata
 * auto-detection) because Hibernate's auto-detection path has a known issue where any
 * problem opening the metadata connection surfaces as a confusing NullPointerException
 * instead of the real error - setting the dialect directly avoids that path entirely.
 */
@Configuration
public class DataSourceConfig {

    @Value("${app.database-url}")
    private String databaseUrl;

    @Value("${app.sqlite-path}")
    private String sqlitePath;

    private boolean usingPostgres;

    @Bean
    public DataSource dataSource() {
        if (databaseUrl != null && !databaseUrl.isBlank()) {
            usingPostgres = true;
            return postgresDataSource(databaseUrl);
        }
        usingPostgres = false;
        return sqliteDataSource(sqlitePath);
    }

    @Bean
    public HibernatePropertiesCustomizer hibernateDialectCustomizer(DataSource dataSource) {
        // Declaring the DataSource as a parameter (even though it's unused below) forces
        // Spring to fully create the dataSource() bean - and therefore set the
        // "usingPostgres" field - before this bean is built.
        return properties -> properties.put(
                "hibernate.dialect",
                usingPostgres
                        ? "org.hibernate.dialect.PostgreSQLDialect"
                        : "org.hibernate.community.dialect.SQLiteDialect"
        );
    }

    private DataSource postgresDataSource(String rawUrl) {
        try {
            // rawUrl looks like: postgresql://user:password@host:port/dbname
            URI uri = new URI(rawUrl);
            String userInfo = uri.getUserInfo();
            String username = null;
            String password = null;
            if (userInfo != null) {
                String[] parts = userInfo.split(":", 2);
                username = parts[0];
                password = parts.length > 1 ? parts[1] : "";
            }
            int port = uri.getPort() == -1 ? 5432 : uri.getPort();
            String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath();

            HikariDataSource ds = new HikariDataSource();
            ds.setJdbcUrl(jdbcUrl);
            if (username != null) {
                ds.setUsername(username);
                ds.setPassword(password);
            }
            ds.setDriverClassName("org.postgresql.Driver");
            return ds;
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid DATABASE_URL: " + rawUrl, e);
        }
    }

    private DataSource sqliteDataSource(String path) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl("jdbc:sqlite:" + path);
        ds.setDriverClassName("org.sqlite.JDBC");
        // SQLite only supports a single writer connection at a time.
        ds.setMaximumPoolSize(1);
        return ds;
    }
}
