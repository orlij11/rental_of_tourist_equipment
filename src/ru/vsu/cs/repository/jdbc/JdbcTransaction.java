package ru.vsu.cs.repository.jdbc;

import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

final class JdbcTransaction {
    private JdbcTransaction() {}

    static <T> T run(DataSource source, String actor, String failureMessage, Work<T> work) {
        try (Connection connection = source.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (var statement = connection.prepareStatement("SELECT set_config('rental.actor', ?, true)")) {
                    statement.setString(1, actor);
                    statement.execute();
                }
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    exception.addSuppressed(rollbackError);
                }
                throw exception;
            }
        } catch (SQLException exception) {
            throw new AppException(ErrorCode.DATABASE, failureMessage, exception);
        }
    }

    @FunctionalInterface
    interface Work<T> {
        T execute(Connection connection) throws SQLException;
    }
}
