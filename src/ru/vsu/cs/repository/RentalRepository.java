package ru.vsu.cs.repository;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.domain.Rental;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RentalRepository {
    default Rental create(Client client, Equipment equipment, LocalDate issueDate, LocalDate plannedReturnDate) {
        return create(client, equipment, issueDate, plannedReturnDate, "console");
    }

    default Optional<Rental> markAsReturned(long id, LocalDate date) {
        return markAsReturned(id, date, "console");
    }

    Rental create(Client client, Equipment equipment, LocalDate issueDate, LocalDate plannedReturnDate, String actor);

    Optional<Rental> markAsReturned(long id, LocalDate actualReturnDate, String actor);

    boolean updatePlannedReturn(long id, LocalDate plannedReturnDate, String version, String actor);

    Optional<Rental> findById(long id);

    List<Rental> findAll();

    List<Rental> findByEquipmentId(long equipmentId);
}
