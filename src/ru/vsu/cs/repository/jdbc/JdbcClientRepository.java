package ru.vsu.cs.repository.jdbc;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;
import ru.vsu.cs.repository.ClientRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcClientRepository implements ClientRepository {
    private static final String INSERT_CLIENT = """
            INSERT INTO clients (full_name, phone)
            VALUES (?, ?)
            RETURNING id
            """;
    private static final String SELECT_BY_ID =
            "SELECT id, full_name, phone FROM clients WHERE id = ?";
    private static final String SELECT_ALL =
            "SELECT id, full_name, phone FROM clients ORDER BY id";

    private final DataSource dataSource;

    public JdbcClientRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Client create(String fullName, String phone) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_CLIENT)) {
            statement.setString(1, fullName);
            statement.setString(2, phone);

            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return new Client(rows.getLong("id"), fullName, phone);
                }
                throw new AppException(ErrorCode.DATABASE, "База данных не вернула ID клиента");
            }
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось сохранить клиента в базе данных", e);
        }
    }

    @Override
    public Optional<Client> findById(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setLong(1, id);

            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readClient(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось найти клиента в базе данных", e);
        }
    }

    @Override
    public List<Client> findAll() {
        List<Client> clients = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(SELECT_ALL)) {
            while (rows.next()) {
                clients.add(readClient(rows));
            }
        } catch (SQLException e) {
            throw new AppException(ErrorCode.DATABASE, "Не удалось получить клиентов из базы данных", e);
        }

        return clients;
    }

    private static Client readClient(ResultSet row) throws SQLException {
        return new Client(row.getLong("id"), row.getString("full_name"), row.getString("phone"));
    }
}
