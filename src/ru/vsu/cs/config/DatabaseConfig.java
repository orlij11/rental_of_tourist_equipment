package ru.vsu.cs.config;

import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;

public final class DatabaseConfig {
    private DatabaseConfig() {
    }

    public static DataSource createDataSource() {
        String url = System.getenv("DB_URL");
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Укажите DB_URL для подключения к PostgreSQL");
        }

        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(url);
        dataSource.setUser(System.getenv("DB_USER"));
        dataSource.setPassword(System.getenv("DB_PASSWORD"));
        return dataSource;
    }
}
