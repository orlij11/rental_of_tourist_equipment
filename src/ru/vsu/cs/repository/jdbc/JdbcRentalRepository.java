package ru.vsu.cs.repository.jdbc;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.domain.Rental;
import ru.vsu.cs.domain.RentalStatus;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;
import ru.vsu.cs.repository.RentalRepository;
import ru.vsu.cs.validation.RentalValidator;
import ru.vsu.cs.validation.RecordVersion;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcRentalRepository implements RentalRepository {
    private static final String LOCK_EQUIPMENT =
            "SELECT id FROM equipment WHERE id = ? FOR NO KEY UPDATE";
    private static final String SELECT_AVAILABILITY = """
            SELECT COALESCE(bool_or(status = 'ACTIVE'), FALSE) AS has_active_rental,
                   MAX(actual_return_date) AS last_return_date
            FROM rentals
            WHERE equipment_id = ?
            """;
    private static final String INSERT_RENTAL = """
            INSERT INTO rentals (client_id, equipment_id, issue_date, planned_return_date)
            VALUES (?, ?, ?, ?)
            RETURNING id
            """;
    static final String SELECT_RENTALS = """
            SELECT r.id, r.issue_date, r.planned_return_date, r.actual_return_date, r.status,
                   c.id AS client_id, c.full_name, c.phone,
                   e.id AS equipment_id, e.name AS equipment_name, e.inventory_number
            FROM rentals r
            JOIN clients c ON c.id = r.client_id
            JOIN equipment e ON e.id = r.equipment_id
            """;
    private static final String SELECT_BY_ID = SELECT_RENTALS + "WHERE r.id = ?";
    private static final String UPDATE_RETURN = """
            UPDATE rentals
            SET actual_return_date = ?, status = 'RETURNED'
            WHERE id = ?
            """;

    private final DataSource dataSource;

    public JdbcRentalRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Rental create(Client client, Equipment equipment, LocalDate issueDate,
                         LocalDate plannedReturnDate, String actor) {
        return JdbcTransaction.run(dataSource, actor, "Не удалось сохранить выдачу в базе данных", connection -> {
            // Serialize the availability check and insert for the same equipment.
            lockEquipment(connection, equipment.getId());
            validateAvailability(connection, equipment.getId(), issueDate);

            try (PreparedStatement statement = connection.prepareStatement(INSERT_RENTAL)) {
                statement.setLong(1, client.getId());
                statement.setLong(2, equipment.getId());
                statement.setObject(3, issueDate);
                statement.setObject(4, plannedReturnDate);

                try (ResultSet rows = statement.executeQuery()) {
                    if (rows.next()) {
                        return new Rental(rows.getLong("id"), client, equipment, issueDate, plannedReturnDate);
                    }
                    throw new SQLException("База данных не вернула ID выдачи");
                }
            }
        });
    }

    @Override
    public Optional<Rental> markAsReturned(long id, LocalDate actualReturnDate, String actor) {
        return JdbcTransaction.run(dataSource, actor, "Не удалось сохранить возврат в базе данных", connection -> {
            Optional<Rental> existing = findOne(connection, SELECT_BY_ID + " FOR UPDATE OF r", id);
            if (existing.isEmpty()) {
                return existing;
            }

            Rental rental = existing.get();
            RentalValidator.validateReturn(rental, actualReturnDate);
            rental.markAsReturned(actualReturnDate);

            try (PreparedStatement statement = connection.prepareStatement(UPDATE_RETURN)) {
                statement.setObject(1, rental.getActualReturnDate());
                statement.setLong(2, id);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("База данных не обновила выдачу");
                }
            }

            return existing;
        });
    }

    @Override
    public boolean updatePlannedReturn(long id, LocalDate plannedReturnDate, String version, String actor) {
        return JdbcTransaction.run(dataSource, actor, "Не удалось исправить плановую дату возврата", connection -> {
            Optional<Rental> existing = findOne(connection, SELECT_BY_ID + " FOR UPDATE OF r", id);
            if (existing.isEmpty()) {
                return false;
            }
            RecordVersion.requireCurrent(version, RecordVersion.of(existing.get()));
            RentalValidator.validateIssueDates(existing.get().getIssueDate(), plannedReturnDate);
            try (var statement = connection.prepareStatement("UPDATE rentals SET planned_return_date = ? WHERE id = ?")) {
                statement.setObject(1, plannedReturnDate);
                statement.setLong(2, id);
                return statement.executeUpdate() == 1;
            }
        });
    }

    @Override
    public Optional<Rental> findById(long id) {
        try (Connection connection = dataSource.getConnection()) {
            return findOne(connection, SELECT_BY_ID, id);
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось найти выдачу в базе данных", e);
        }
    }

    @Override
    public List<Rental> findAll() {
        return findRentals(SELECT_RENTALS + "ORDER BY r.id", null);
    }

    @Override
    public List<Rental> findByEquipmentId(long equipmentId) {
        return findRentals(SELECT_RENTALS + "WHERE r.equipment_id = ? ORDER BY r.id", equipmentId);
    }

    private void lockEquipment(Connection connection, long equipmentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_EQUIPMENT)) {
            statement.setLong(1, equipmentId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new AppException(ErrorCode.NOT_FOUND, "Снаряжение с ID " + equipmentId + " не найдено");
                }
            }
        }
    }

    private void validateAvailability(Connection connection, long equipmentId, LocalDate issueDate)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_AVAILABILITY)) {
            statement.setLong(1, equipmentId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                RentalValidator.validateAvailability(rows.getBoolean("has_active_rental"),
                        rows.getObject("last_return_date", LocalDate.class), issueDate);
            }
        }
    }

    private Optional<Rental> findOne(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readRental(rows)) : Optional.empty();
            }
        }
    }

    private List<Rental> findRentals(String sql, Long equipmentId) {
        List<Rental> rentals = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (equipmentId != null) {
                statement.setLong(1, equipmentId);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    rentals.add(readRental(rows));
                }
            }
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось получить выдачи из базы данных", e);
        }

        return rentals;
    }

    static Rental readRental(ResultSet row) throws SQLException {
        Client client = new Client(row.getLong("client_id"), row.getString("full_name"), row.getString("phone"));
        Equipment equipment = new Equipment(row.getLong("equipment_id"), row.getString("equipment_name"),
                row.getString("inventory_number"));
        return Rental.restore(row.getLong("id"), client, equipment,
                row.getObject("issue_date", LocalDate.class),
                row.getObject("planned_return_date", LocalDate.class),
                row.getObject("actual_return_date", LocalDate.class),
                RentalStatus.valueOf(row.getString("status")));
    }
}
