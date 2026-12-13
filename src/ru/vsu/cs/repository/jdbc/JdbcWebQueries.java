package ru.vsu.cs.repository.jdbc;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.domain.Rental;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class JdbcWebQueries {
    private static final String CYRILLIC_UPPER = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ";
    private static final String CYRILLIC_LOWER = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя";
    private static final DateTimeFormatter AUDIT_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private final DataSource source;

    public JdbcWebQueries(DataSource source) {
        this.source = source;
    }

    public List<Client> clients(String query, int limit, int offset) {
        String digits = query.matches("[+()0-9 .-]+") ? query.replaceAll("[^0-9]", "") : "";
        return list("""
                SELECT id, full_name, phone FROM clients
                WHERE %s OR strpos(phone, ?) > 0
                    OR (? <> '' AND strpos(regexp_replace(phone, '[^0-9]', '', 'g'), ?) > 0)
                ORDER BY id LIMIT ? OFFSET ?
                """.formatted(contains("full_name")), JdbcClientRepository::readClient,
                query.toLowerCase(Locale.ROOT), query, digits, digits, limit, offset);
    }

    public List<Equipment> equipment(String query, boolean availableOnly, int limit, int offset) {
        String folded = query.toLowerCase(Locale.ROOT);
        return list("""
                SELECT e.id, e.name, e.inventory_number FROM equipment e
                WHERE (%s OR %s) AND (
                    NOT ? OR NOT EXISTS (
                        SELECT 1 FROM rentals r WHERE r.equipment_id = e.id AND r.status = 'ACTIVE'
                    )
                )
                ORDER BY e.id LIMIT ? OFFSET ?
                """.formatted(contains("e.name"), contains("e.inventory_number")), JdbcEquipmentRepository::readEquipment,
                folded, folded, availableOnly, limit, offset);
    }

    public List<Rental> rentals(boolean overdueOnly, LocalDate today, int limit, int offset) {
        return list(JdbcRentalRepository.SELECT_RENTALS + """
                WHERE NOT ? OR (r.status = 'ACTIVE' AND r.planned_return_date < ?)
                ORDER BY r.id DESC LIMIT ? OFFSET ?
                """, JdbcRentalRepository::readRental, overdueOnly, today, limit, offset);
    }

    public List<AuditEntry> audit(int limit, int offset) {
        return list("""
                SELECT occurred_at, actor, entity, entity_id, action, previous_due_date, new_due_date
                FROM audit_log ORDER BY id DESC LIMIT ? OFFSET ?
                """, row -> new AuditEntry(
                row.getObject("occurred_at", OffsetDateTime.class).atZoneSameInstant(ZoneId.systemDefault()).format(AUDIT_TIME),
                row.getString("actor"), row.getString("entity"), row.getLong("entity_id"), row.getString("action"),
                row.getObject("previous_due_date", LocalDate.class), row.getObject("new_due_date", LocalDate.class)),
                limit, offset);
    }

    // The Cyrillic mapping also works in databases initialized with the C locale.
    private static String contains(String column) {
        return "strpos(lower(translate(%s, '%s', '%s')), ?) > 0"
                .formatted(column, CYRILLIC_UPPER, CYRILLIC_LOWER);
    }

    private <T> List<T> list(String sql, RowReader<T> reader, Object... parameters) {
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            try (var rows = statement.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(reader.read(rows));
                }
                return result;
            }
        } catch (SQLException exception) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось загрузить список", exception);
        }
    }

    @FunctionalInterface
    private interface RowReader<T> {
        T read(ResultSet row) throws SQLException;
    }

    public record AuditEntry(String time, String actor, String entity, long entityId, String action,
                             LocalDate previousDueDate, LocalDate newDueDate) {
        public String getTime() { return time; }
        public String getActor() { return actor; }
        public String getEntity() { return entity; }
        public long getEntityId() { return entityId; }
        public String getAction() { return action; }
        public LocalDate getPreviousDueDate() { return previousDueDate; }
        public LocalDate getNewDueDate() { return newDueDate; }
    }
}
