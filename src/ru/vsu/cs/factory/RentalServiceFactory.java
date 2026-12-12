package ru.vsu.cs.factory;

import ru.vsu.cs.repository.jdbc.JdbcRentalRepository;
import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.service.EquipmentService;
import ru.vsu.cs.service.RentalService;

import javax.sql.DataSource;

final class RentalServiceFactory {
    private RentalServiceFactory() {
    }

    static RentalService create(DataSource dataSource, ClientService clients, EquipmentService equipment) {
        return new RentalService(new JdbcRentalRepository(dataSource), clients, equipment);
    }
}
