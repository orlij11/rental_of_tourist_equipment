package ru.vsu.cs.ui.command;

import ru.vsu.cs.domain.Rental;
import ru.vsu.cs.domain.RentalStatus;
import ru.vsu.cs.service.RentalService;
import ru.vsu.cs.ui.ConsoleHelper;

import java.time.LocalDate;
import java.util.List;

public final class RentalCommands {
    private final ConsoleHelper console;
    private final RentalService rentalService;

    public RentalCommands(ConsoleHelper console, RentalService rentalService) {
        this.console = console;
        this.rentalService = rentalService;
    }

    public List<Command> commands() {
        return List.of(
                new Command("rental-create", "Выдать снаряжение", this::createRental),
                new Command("rental-return", "Вернуть снаряжение", this::returnEquipment),
                new Command("rental-list", "Показать выдачи", this::showRentals)
        );
    }

    private void createRental() {
        long clientId = console.readLong("ID клиента: ");
        long equipmentId = console.readLong("ID снаряжения: ");
        LocalDate issueDate = console.readDate("Дата выдачи (ГГГГ-ММ-ДД): ");
        LocalDate plannedReturnDate = console.readDate(
                "Плановая дата возврата (ГГГГ-ММ-ДД): ");

        Rental rental = rentalService.createRental(
                clientId, equipmentId, issueDate, plannedReturnDate);
        console.printLine("Выдача оформлена. ID: " + rental.getId());
    }

    private void returnEquipment() {
        long rentalId = console.readLong("ID выдачи: ");
        LocalDate actualReturnDate = console.readDate(
                "Фактическая дата возврата (ГГГГ-ММ-ДД): ");

        rentalService.returnEquipment(rentalId, actualReturnDate);
        console.printLine("Возврат оформлен.");
    }

    private void showRentals() {
        List<Rental> rentals = rentalService.getAllRentals();
        if (rentals.isEmpty()) {
            console.printLine("Выдач пока нет.");
            return;
        }

        for (Rental rental : rentals) {
            String status = rental.getStatus() == RentalStatus.ACTIVE
                    ? "Выдано" : "Возвращено";
            LocalDate actualReturn = rental.getActualReturnDate();
            String returnText = actualReturn == null
                    ? "не возвращено" : actualReturn.toString();

            console.printLine("Выдача №" + rental.getId() + " | " + status);
            console.printLine("Клиент: " + rental.getClient().getFullName());
            console.printLine("Снаряжение: " + rental.getEquipment().getName()
                    + " | " + rental.getEquipment().getInventoryNumber());
            console.printLine("Выдано: " + rental.getIssueDate()
                    + " | Плановый возврат: " + rental.getPlannedReturnDate());
            console.printLine("Фактический возврат: " + returnText);
            console.printLine("");
        }
    }
}
