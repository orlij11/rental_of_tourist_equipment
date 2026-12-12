package ru.vsu.cs.factory;

import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.service.EquipmentService;
import ru.vsu.cs.service.RentalService;
import ru.vsu.cs.ui.ConsoleHelper;
import ru.vsu.cs.ui.ConsoleUI;
import ru.vsu.cs.ui.command.ClientCommands;
import ru.vsu.cs.ui.command.EquipmentCommands;
import ru.vsu.cs.ui.command.RentalCommands;

public final class ConsoleUIFactory {
    private ConsoleUIFactory() {
    }

    public static ConsoleUI create(ClientService clients,
                                   EquipmentService equipment,
                                   RentalService rentals) {
        ConsoleHelper console = new ConsoleHelper();
        ConsoleUI ui = new ConsoleUI(console);

        new ClientCommands(console, clients).commands().forEach(ui::register);
        new EquipmentCommands(console, equipment).commands().forEach(ui::register);
        new RentalCommands(console, rentals).commands().forEach(ui::register);

        return ui;
    }
}
