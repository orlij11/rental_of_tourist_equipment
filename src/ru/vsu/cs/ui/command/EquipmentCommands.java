package ru.vsu.cs.ui.command;

import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.service.EquipmentService;
import ru.vsu.cs.ui.ConsoleHelper;

import java.util.List;

public final class EquipmentCommands {
    private final ConsoleHelper console;
    private final EquipmentService equipmentService;

    public EquipmentCommands(ConsoleHelper console, EquipmentService equipmentService) {
        this.console = console;
        this.equipmentService = equipmentService;
    }

    public List<Command> commands() {
        return List.of(
                new Command("equipment-add", "Добавить снаряжение", this::addEquipment),
                new Command("equipment-list", "Показать снаряжение", this::showEquipment)
        );
    }

    private void addEquipment() {
        String name = console.readString("Название снаряжения: ");
        String inventoryNumber = console.readString("Инвентарный номер: ");

        Equipment equipment = equipmentService.addEquipment(name, inventoryNumber);
        console.printLine("Снаряжение добавлено. ID: " + equipment.getId());
    }

    private void showEquipment() {
        List<Equipment> items = equipmentService.getAllEquipment();
        if (items.isEmpty()) {
            console.printLine("Снаряжения пока нет.");
            return;
        }

        console.printLine("ID | Название | Инвентарный номер");
        for (Equipment equipment : items) {
            console.printLine(equipment.getId() + " | " + equipment.getName()
                    + " | " + equipment.getInventoryNumber());
        }
    }
}
