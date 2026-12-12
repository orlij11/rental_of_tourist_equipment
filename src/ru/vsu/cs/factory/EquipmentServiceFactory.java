package ru.vsu.cs.factory;

import ru.vsu.cs.repository.jdbc.JdbcEquipmentRepository;
import ru.vsu.cs.service.EquipmentService;
import ru.vsu.cs.validation.InputValidator;

import javax.sql.DataSource;

final class EquipmentServiceFactory {
    private EquipmentServiceFactory() {
    }

    static EquipmentService create(DataSource dataSource, InputValidator validator) {
        return new EquipmentService(new JdbcEquipmentRepository(dataSource), validator);
    }
}
