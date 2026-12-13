package ru.vsu.cs.web;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;

final class StaffAccounts {
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;
    private final Map<String, Account> accounts;
    private final Semaphore verificationSlots = new Semaphore(4);

    private StaffAccounts(Map<String, Account> accounts) {
        this.accounts = Map.copyOf(accounts);
    }

    static StaffAccounts load() {
        String file = System.getenv("RENTAL_ACCOUNTS_FILE");
        if (file == null || file.isBlank()) {
            throw new IllegalStateException("Укажите RENTAL_ACCOUNTS_FILE");
        }
        Map<String, Account> accounts = new HashMap<>();
        try {
            for (String line : Files.readAllLines(Path.of(file))) {
                if (!line.isBlank()) {
                    addAccount(accounts, line.split("\\t", -1));
                }
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw new IllegalStateException("Не удалось загрузить учётные записи сотрудников", exception);
        }
        if (accounts.values().stream().noneMatch(account -> account.staff().admin())) {
            throw new IllegalStateException("В файле учётных записей нужен хотя бы один администратор");
        }
        return new StaffAccounts(accounts);
    }

    private static void addAccount(Map<String, Account> accounts, String[] fields) {
        if (fields.length != 4 || !fields[0].matches("[a-zA-Z0-9._-]{1,48}") || "console".equals(fields[0])) {
            throw new IllegalArgumentException("Некорректная запись сотрудника");
        }
        Role role = Role.valueOf(fields[1]);
        byte[] salt = Base64.getDecoder().decode(fields[2]);
        byte[] hash = Base64.getDecoder().decode(fields[3]);
        if (salt.length != SALT_BYTES || hash.length != HASH_BYTES
                || accounts.putIfAbsent(fields[0], new Account(new Staff(fields[0], role), salt, hash)) != null) {
            throw new IllegalArgumentException("Некорректная или повторяющаяся запись сотрудника");
        }
    }

    Staff authenticate(String username, String password) {
        if (username == null || username.length() > 48 || password == null || password.length() > 256) {
            return null;
        }
        if (!verificationSlots.tryAcquire()) {
            return null;
        }
        try {
            Account account = accounts.get(username);
            byte[] salt = account == null ? new byte[SALT_BYTES] : account.salt();
            byte[] expected = account == null ? new byte[HASH_BYTES] : account.hash();
            boolean valid = MessageDigest.isEqual(expected, hashPassword(password, salt));
            return valid && account != null ? account.staff() : null;
        } finally {
            verificationSlots.release();
        }
    }

    private static byte[] hashPassword(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, HASH_BYTES * Byte.SIZE);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Алгоритм проверки пароля недоступен", exception);
        } finally {
            spec.clearPassword();
        }
    }

    record Staff(String name, Role role) implements Serializable {
        boolean admin() {
            return role == Role.ADMIN;
        }
    }

    private enum Role { OPERATOR, ADMIN }

    private record Account(Staff staff, byte[] salt, byte[] hash) {}
}
