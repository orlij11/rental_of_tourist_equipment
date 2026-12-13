package ru.vsu.cs.validation;

import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;

import java.util.regex.Pattern;

public class InputValidator {
    private static final Pattern PHONE_FORMAT = Pattern.compile(
            "\\+?(?:[0-9]+[ -]?)?(?:\\([0-9]+\\)[ -]?)?[0-9]+(?:[ -][0-9]+)*"
    );

    public void validateClient(String fullName, String phone) {
        if (fullName == null || fullName.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION,
                    "ФИО клиента не должно быть пустым");
        }

        if (fullName.trim().length() > 160) {
            throw new AppException(ErrorCode.VALIDATION, "ФИО клиента должно содержать не более 160 символов");
        }

        if (phone == null || phone.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION,
                    "Телефон клиента не должен быть пустым");
        }

        String value = phone.trim();
        if (value.length() > 40) {
            throw new AppException(ErrorCode.VALIDATION, "Телефон должен содержать не более 40 символов");
        }
        int digitCount = value.replaceAll("[^0-9]", "").length();

        if (digitCount < 7 || digitCount > 15 || !PHONE_FORMAT.matcher(value).matches()) {
            throw new AppException(ErrorCode.VALIDATION,
                    "Неверный формат телефона. Введите от 7 до 15 цифр, например +7 (900) 123-45-67");
        }
    }

    public void validateEquipment(String name, String inventoryNumber) {
        if (name == null || name.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION,
                    "Название снаряжения не должно быть пустым");
        }

        if (name.trim().length() > 160) {
            throw new AppException(ErrorCode.VALIDATION, "Название снаряжения должно содержать не более 160 символов");
        }

        if (inventoryNumber == null || inventoryNumber.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION,
                    "Инвентарный номер не должен быть пустым");
        }
        if (inventoryNumber.trim().length() > 80) {
            throw new AppException(ErrorCode.VALIDATION, "Инвентарный номер должен содержать не более 80 символов");
        }
    }
}