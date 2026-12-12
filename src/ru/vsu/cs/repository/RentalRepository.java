package ru.vsu.cs.repository;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.domain.Rental;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RentalRepository {
    Rental create(Client client, Equipment equipment, LocalDate issueDate, LocalDate plannedReturnDate);

    Optional<Rental> markAsReturned(long id, LocalDate actualReturnDate);

    Optional<Rental> findById(long id);

    List<Rental> findAll();

    List<Rental> findByEquipmentId(long equipmentId);
}
