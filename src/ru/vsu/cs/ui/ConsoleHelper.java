package ru.vsu.cs.ui;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import java.util.function.Function;

public class ConsoleHelper {
    private final Scanner scanner = new Scanner(
            System.in, StandardCharsets.UTF_8
    );

    public void printLine(String text) {
        System.out.println(text);
    }

    public String readString(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new EndOfInputException();
        }
        return scanner.nextLine().trim();
    }

    public long readLong(String prompt) {
        return readParsed(prompt, Long::parseLong, "Введите целое число, например 1.");
    }

    public LocalDate readDate(String prompt) {
        return readParsed(prompt, LocalDate::parse,
                "Введите существующую дату в формате ГГГГ-ММ-ДД, например 2026-11-15.");
    }

    private <T> T readParsed(String prompt, Function<String, T> parser, String errorMessage) {
        T value = null;
        while (value == null) {
            String input = readString(prompt);
            try {
                value = parser.apply(input);
            } catch (NumberFormatException | DateTimeParseException e) {
                printLine(errorMessage);
            }
        }
        return value;
    }

    static final class EndOfInputException extends RuntimeException {
    }
}
