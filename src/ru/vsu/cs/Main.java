package ru.vsu.cs;

import ru.vsu.cs.config.DatabaseConfig;
import ru.vsu.cs.config.DatabaseMigrator;
import ru.vsu.cs.factory.ApplicationFactory;

import javax.sql.DataSource;

public class Main {
    public static void main(String[] args) {
        DataSource dataSource = DatabaseConfig.createDataSource();
        DatabaseMigrator.migrate(dataSource);
        ApplicationFactory.create(dataSource).run();
    }
}
