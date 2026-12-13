package ru.vsu.cs.repository;

import ru.vsu.cs.domain.Equipment;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository {
    default Optional<Equipment> create(String name, String inventoryNumber) {
        return create(name, inventoryNumber, "console");
    }

    /** Returns an empty result if the inventory number is already in use. */
    Optional<Equipment> create(String name, String inventoryNumber, String actor);

    Optional<Equipment> update(long id, String name, String inventoryNumber, String version, String actor);

    Optional<Equipment> findById(long id);

    Optional<Equipment> findByInventoryNumber(String inventoryNumber);

    List<Equipment> findAll();
}
