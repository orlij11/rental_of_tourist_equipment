package ru.vsu.cs.validation;

import ru.vsu.cs.domain.Rental;
import ru.vsu.cs.domain.RentalStatus;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;

import java.time.LocalDate;

public final class RentalValidator {
    private RentalValidator() {
    }

    public static void validateIssueDates(LocalDate issueDate, LocalDate plannedReturnDate) {
        if (issueDate == null || plannedReturnDate == null) {
            throw new AppException(ErrorCode.VALIDATION, "Укажите даты выдачи и возврата");
        }

        if (issueDate.isAfter(LocalDate.now())) {
            throw new AppException(ErrorCode.VALIDATION, "Дата выдачи не может быть в будущем");
        }

        if (plannedReturnDate.isBefore(issueDate)) {
            throw new AppException(ErrorCode.VALIDATION, "Плановая дата возврата не может быть раньше даты выдачи");
        }
    }

    public static void validateAvailability(boolean hasActiveRental, LocalDate lastReturnDate, LocalDate issueDate) {
        if (hasActiveRental) {
            throw new AppException(ErrorCode.BUSINESS_RULE, "Снаряжение уже выдано и ещё не возвращено");
        }

        if (lastReturnDate != null && issueDate.isBefore(lastReturnDate)) {
            throw new AppException(ErrorCode.BUSINESS_RULE,
                    "Дата новой выдачи должна быть не раньше " + lastReturnDate);
        }
    }

    public static void validateReturn(Rental rental, LocalDate returnDate) {
        if (rental.getStatus() == RentalStatus.RETURNED) {
            throw new AppException(ErrorCode.BUSINESS_RULE, "По этой выдаче снаряжение уже возвращено");
        }

        if (returnDate == null) {
            throw new AppException(ErrorCode.VALIDATION, "Укажите фактическую дату возврата");
        }

        if (returnDate.isBefore(rental.getIssueDate())) {
            throw new AppException(ErrorCode.VALIDATION, "Дата возврата не может быть раньше даты выдачи");
        }

        if (returnDate.isAfter(LocalDate.now())) {
            throw new AppException(ErrorCode.VALIDATION, "Фактическая дата возврата не может быть в будущем");
        }
    }
}
