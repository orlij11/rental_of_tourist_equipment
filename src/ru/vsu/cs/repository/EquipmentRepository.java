package ru.vsu.cs.repository;

import ru.vsu.cs.domain.Equipment;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository {
    /** Returns an empty result if the inventory number is already in use. */
    Optional<Equipment> create(String name, String inventoryNumber);

    Optional<Equipment> findById(long id);

    Optional<Equipment> findByInventoryNumber(String inventoryNumber);

    List<Equipment> findAll();
}
