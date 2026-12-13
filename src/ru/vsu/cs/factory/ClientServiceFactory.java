package ru.vsu.cs.factory;

import ru.vsu.cs.repository.jdbc.JdbcClientRepository;
import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.validation.InputValidator;

import javax.sql.DataSource;

final class ClientServiceFactory {
    private ClientServiceFactory() {
    }

    static ClientService create(DataSource dataSource, InputValidator validator) {
        return new ClientService(new JdbcClientRepository(dataSource), validator);
    }
}
