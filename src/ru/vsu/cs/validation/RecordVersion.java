package ru.vsu.cs.validation;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.domain.Rental;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

public final class RecordVersion {
    private RecordVersion() {}

    public static String of(Client client) {
        return digest("client", Long.toString(client.getId()), client.getFullName(), client.getPhone());
    }

    public static String of(Equipment item) {
        return digest("equipment", Long.toString(item.getId()), item.getName(), item.getInventoryNumber());
    }

    public static String of(Rental rental) {
        return digest("rental", Long.toString(rental.getId()), rental.getIssueDate().toString(),
                rental.getPlannedReturnDate().toString(), Objects.toString(rental.getActualReturnDate(), ""),
                rental.getStatus().name());
    }

    public static void requireCurrent(String submitted, String current) {
        if (!current.equals(submitted)) {
            throw new AppException(ErrorCode.BUSINESS_RULE,
                    "Запись уже изменилась. Откройте актуальные данные и повторите исправление.");
        }
    }

    private static String digest(String... fields) {
        try {
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            ByteBuffer length = ByteBuffer.allocate(Integer.BYTES);
            for (String field : fields) {
                byte[] bytes = field.getBytes(StandardCharsets.UTF_8);
                length.clear();
                length.putInt(bytes.length);
                hash.update(length.array());
                hash.update(bytes);
            }
            return HexFormat.of().formatHex(hash.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен", exception);
        }
    }
}
