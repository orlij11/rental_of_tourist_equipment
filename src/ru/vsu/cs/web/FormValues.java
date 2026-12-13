package ru.vsu.cs.web;

import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

final class FormValues {
    private FormValues() {
    }

    static long positiveId(String value, String errorMessage) {
        long id;
        try {
            id = Long.parseLong(value);
        } catch (NumberFormatException exception) {
            throw new AppException(ErrorCode.VALIDATION, errorMessage);
        }
        if (id <= 0) {
            throw new AppException(ErrorCode.VALIDATION, errorMessage);
        }
        return id;
    }

    static LocalDate date(String value, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION, errorMessage);
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() < 1 || date.getYear() > 9999) {
                throw new AppException(ErrorCode.VALIDATION, errorMessage);
            }
            return date;
        } catch (DateTimeParseException exception) {
            throw new AppException(ErrorCode.VALIDATION, errorMessage);
        }
    }
}
