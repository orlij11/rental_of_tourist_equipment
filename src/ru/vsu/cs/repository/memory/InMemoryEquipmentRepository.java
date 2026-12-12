package ru.vsu.cs.repository.memory;

import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.id.IdProvider;
import ru.vsu.cs.repository.EquipmentRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryEquipmentRepository implements EquipmentRepository {
    private final Map<Long, Equipment> equipmentById = new LinkedHashMap<>();
    private final IdProvider idProvider = new IdProvider();

    @Override
    public synchronized Optional<Equipment> create(String name, String inventoryNumber) {
        if (findByInventoryNumber(inventoryNumber).isPresent()) {
            return Optional.empty();
        }

        Equipment equipment = new Equipment(idProvider.nextId(), name, inventoryNumber);
        equipmentById.put(equipment.getId(), equipment);
        return Optional.of(equipment);
    }

    @Override
    public synchronized Optional<Equipment> findById(long id) {
        return Optional.ofNullable(equipmentById.get(id));
    }

    @Override
    public synchronized Optional<Equipment> findByInventoryNumber(String inventoryNumber) {
        for (Equipment item : equipmentById.values()) {
            if (item.getInventoryNumber().equals(inventoryNumber)) {
                return Optional.of(item);
            }
        }

        return Optional.empty();
    }

    @Override
    public synchronized List<Equipment> findAll() {
        return new ArrayList<>(equipmentById.values());
    }
}
