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
        Services services = createServices(dataSource);
        return ConsoleUIFactory.create(services.clients(), services.equipment(), services.rentals());
    }

    public static Services createServices(DataSource dataSource) {
        InputValidator validator = new InputValidator();

        ClientService clients = ClientServiceFactory.create(dataSource, validator);
        EquipmentService equipment = EquipmentServiceFactory.create(dataSource, validator);
        RentalService rentals = RentalServiceFactory.create(dataSource, clients, equipment);

        return new Services(clients, equipment, rentals);
    }

    public record Services(ClientService clients, EquipmentService equipment, RentalService rentals) {
    }
}
