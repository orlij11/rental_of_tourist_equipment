package ru.vsu.cs.factory;

import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.service.EquipmentService;
import ru.vsu.cs.service.RentalService;
import ru.vsu.cs.ui.ConsoleCommands;
import ru.vsu.cs.ui.ConsoleHelper;
import ru.vsu.cs.ui.ConsoleUI;
import ru.vsu.cs.ui.command.Command;

public final class ConsoleUIFactory {
    private ConsoleUIFactory() {
    }

    public static ConsoleUI create(ClientService clients,
                                   EquipmentService equipment,
                                   RentalService rentals) {
        ConsoleHelper console = new ConsoleHelper();
        ConsoleCommands actions = new ConsoleCommands(console, clients, equipment, rentals);
        ConsoleUI ui = new ConsoleUI(console);

        ui.register("client-add", new Command("Добавить клиента", actions::addClient));
        ui.register("client-list", new Command("Показать клиентов", actions::showClients));
        ui.register("equipment-add", new Command("Добавить снаряжение", actions::addEquipment));
        ui.register("equipment-list", new Command("Показать снаряжение", actions::showEquipment));
        ui.register("rental-create", new Command("Выдать снаряжение", actions::createRental));
        ui.register("rental-return", new Command("Вернуть снаряжение", actions::returnEquipment));
        ui.register("rental-list", new Command("Показать выдачи", actions::showRentals));

        return ui;
    }
}