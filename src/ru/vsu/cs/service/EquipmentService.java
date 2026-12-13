package ru.vsu.cs.service;

import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;
import ru.vsu.cs.repository.EquipmentRepository;
import ru.vsu.cs.validation.InputValidator;

import java.util.List;
import java.util.Optional;

public class EquipmentService {
    private final EquipmentRepository equipmentRepository;
    private final InputValidator validator;

    public EquipmentService(EquipmentRepository equipmentRepository, InputValidator validator) {
        this.equipmentRepository = equipmentRepository;
        this.validator = validator;
    }

    public Equipment addEquipment(String name, String inventoryNumber) {
        return addEquipment(name, inventoryNumber, "console");
    }

    public Equipment addEquipment(String name, String inventoryNumber, String actor) {
        validator.validateEquipment(name, inventoryNumber);

        String trimmedName = name.trim();
        String trimmedInventoryNumber = inventoryNumber.trim();

        return equipmentRepository.create(trimmedName, trimmedInventoryNumber, actor)
                .orElseThrow(() -> new AppException(
                        ErrorCode.BUSINESS_RULE,
                        "Снаряжение с инвентарным номером " + trimmedInventoryNumber + " уже существует"
                ));
    }

    public void correctEquipment(long id, String name, String inventoryNumber, String version, String actor) {
        validator.validateEquipment(name, inventoryNumber);
        equipmentRepository.update(id, name.trim(), inventoryNumber.trim(), version, actor)
                .orElseThrow(() -> equipmentNotFound(id));
    }

    public List<Equipment> getAllEquipment() {
        return equipmentRepository.findAll();
    }

    public Equipment getEquipmentById(long id) {
        Optional<Equipment> result = equipmentRepository.findById(id);

        if (result.isEmpty()) {
            throw equipmentNotFound(id);
        }

        return result.get();
    }

    private AppException equipmentNotFound(long id) {
        return new AppException(ErrorCode.NOT_FOUND, "Снаряжение с ID " + id + " не найдено");
    }
}
