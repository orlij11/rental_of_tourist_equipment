package ru.vsu.cs.factory;

import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.service.EquipmentService;
import ru.vsu.cs.service.RentalService;
import ru.vsu.cs.ui.ConsoleUI;
import ru.vsu.cs.validation.InputValidator;

import javax.sql.DataSource;

public final class ApplicationFactory {
    private ApplicationFactory() {
    }

    public static ConsoleUI create(DataSource dataSource) {
        InputValidator validator = new InputValidator();

        ClientService clients = ClientServiceFactory.create(dataSource, validator);
        EquipmentService equipment = EquipmentServiceFactory.create(dataSource, validator);
        RentalService rentals = RentalServiceFactory.create(dataSource, clients, equipment);

        return ConsoleUIFactory.create(clients, equipment, rentals);
    }
}
