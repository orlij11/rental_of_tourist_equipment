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
        validator.validateEquipment(name, inventoryNumber);

        String trimmedName = name.trim();
        String trimmedInventoryNumber = inventoryNumber.trim();

        return equipmentRepository.create(trimmedName, trimmedInventoryNumber)
                .orElseThrow(() -> new AppException(
                        ErrorCode.BUSINESS_RULE,
                        "Снаряжение с инвентарным номером " + trimmedInventoryNumber + " уже существует"
                ));
    }

    public List<Equipment> getAllEquipment() {
        return equipmentRepository.findAll();
    }

    public Equipment getEquipmentById(long id) {
        Optional<Equipment> result = equipmentRepository.findById(id);

        if (result.isEmpty()) {
            throw new AppException(
                    ErrorCode.NOT_FOUND,
                    "Снаряжение с ID " + id + " не найдено"
            );
        }

        return result.get();
    }
}
