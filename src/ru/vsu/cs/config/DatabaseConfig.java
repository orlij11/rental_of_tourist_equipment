package ru.vsu.cs.config;

import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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
        dataSource.setPassword(password());
        dataSource.setConnectTimeout(3);
        dataSource.setSocketTimeout(10);
        return dataSource;
    }

    public static boolean migrateOnStartup() {
        return !"false".equalsIgnoreCase(System.getenv("RENTAL_MIGRATE"));
    }

    private static String password() {
        String file = System.getenv("DB_PASSWORD_FILE");
        if (file == null || file.isBlank()) {
            return System.getenv("DB_PASSWORD");
        }
        try {
            return Files.readString(Path.of(file)).replaceFirst("[\\r\\n]+$", "");
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать файл пароля PostgreSQL", exception);
        }
    }
}
