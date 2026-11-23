package ru.vsu.cs.factory;

import ru.vsu.cs.id.IdProvider;
import ru.vsu.cs.repository.memory.InMemoryClientRepository;
import ru.vsu.cs.repository.memory.InMemoryEquipmentRepository;
import ru.vsu.cs.repository.memory.InMemoryRentalRepository;
import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.service.EquipmentService;
import ru.vsu.cs.service.RentalService;
import ru.vsu.cs.ui.ConsoleUI;
import ru.vsu.cs.validation.InputValidator;

public final class ApplicationFactory {
    private ApplicationFactory() {
    }

    public static ConsoleUI create() {
        InputValidator validator = new InputValidator();

        ClientService clients = new ClientService(
                new InMemoryClientRepository(), new IdProvider(), validator);
        EquipmentService equipment = new EquipmentService(
                new InMemoryEquipmentRepository(), new IdProvider(), validator);
        RentalService rentals = new RentalService(
                new InMemoryRentalRepository(), clients, equipment, new IdProvider());

        return ConsoleUIFactory.create(clients, equipment, rentals);
    }
}