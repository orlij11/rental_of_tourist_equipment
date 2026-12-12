package ru.vsu.cs.repository.jdbc;

import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;
import ru.vsu.cs.repository.EquipmentRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcEquipmentRepository implements EquipmentRepository {
    private static final String INSERT_EQUIPMENT = """
            INSERT INTO equipment (name, inventory_number)
            VALUES (?, ?)
            ON CONFLICT (inventory_number) DO NOTHING
            RETURNING id
            """;
    private static final String SELECT_BY_ID =
            "SELECT id, name, inventory_number FROM equipment WHERE id = ?";
    private static final String SELECT_BY_INVENTORY_NUMBER =
            "SELECT id, name, inventory_number FROM equipment WHERE inventory_number = ?";
    private static final String SELECT_ALL =
            "SELECT id, name, inventory_number FROM equipment ORDER BY id";

    private final DataSource dataSource;

    public JdbcEquipmentRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<Equipment> create(String name, String inventoryNumber) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_EQUIPMENT)) {
            statement.setString(1, name);
            statement.setString(2, inventoryNumber);

            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return Optional.of(new Equipment(rows.getLong("id"), name, inventoryNumber));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось сохранить снаряжение в базе данных", e);
        }
    }

    @Override
    public Optional<Equipment> findById(long id) {
        return findOne(SELECT_BY_ID, id);
    }

    @Override
    public Optional<Equipment> findByInventoryNumber(String inventoryNumber) {
        return findOne(SELECT_BY_INVENTORY_NUMBER, inventoryNumber);
    }

    @Override
    public List<Equipment> findAll() {
        List<Equipment> equipment = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(SELECT_ALL)) {
            while (rows.next()) {
                equipment.add(readEquipment(rows));
            }
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось получить снаряжение из базы данных", e);
        }

        return equipment;
    }

    private Optional<Equipment> findOne(String sql, Object parameter) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, parameter);

            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readEquipment(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось найти снаряжение в базе данных", e);
        }
    }

    private static Equipment readEquipment(ResultSet row) throws SQLException {
        return new Equipment(row.getLong("id"), row.getString("name"), row.getString("inventory_number"));
    }
}
