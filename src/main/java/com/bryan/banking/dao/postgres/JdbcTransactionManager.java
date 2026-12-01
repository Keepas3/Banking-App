package com.bryan.banking.dao.postgres;

import com.bryan.banking.dao.interfaces.TransactionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

public class JdbcTransactionManager implements TransactionManager {

    private final Connection connection;

    public JdbcTransactionManager(Connection connection) {
        this.connection = connection;
    }

    @Override
    public <T> T runInTransaction(Supplier<T> work) {
        try {
            connection.setAutoCommit(false);
            T result = work.get();
            connection.commit();
            return result;
        } catch (RuntimeException e) {
            rollbackQuietly();
            throw e;
        } catch (SQLException e) {
            rollbackQuietly();
            throw new RuntimeException("Database transaction failed: " + e.getMessage(), e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to restore auto-commit: " + e.getMessage(), e);
            }
        }
    }

    private void rollbackQuietly() {
        try {
            connection.rollback();
        } catch (SQLException e) {
            System.err.println("Warning: rollback failed: " + e.getMessage());
        }
    }
}
