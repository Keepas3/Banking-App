package com.bryan.banking.dao.postgres;

import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.model.Transaction;
import com.bryan.banking.model.TransactionType;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAOImpl implements TransactionDAO {

    private final Connection connection;

    public TransactionDAOImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Transaction create(Transaction transaction) {
        String sql = "INSERT INTO transactions (account_id, type, amount, balance_after, initiated_by_employee_id, description) VALUES (?, ?, ?, ?, ?, ?) RETURNING id, timestamp";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, transaction.getAccountId());
            ps.setString(2, transaction.getType().name());
            ps.setBigDecimal(3, transaction.getAmount());
            ps.setBigDecimal(4, transaction.getBalanceAfter());
            if (transaction.getInitiatedByEmployeeId() != null) {
                ps.setInt(5, transaction.getInitiatedByEmployeeId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setString(6, transaction.getDescription());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                transaction.setId(rs.getInt("id"));
                transaction.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
            }
            return transaction;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create transaction: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Transaction> findByAccountId(int accountId) {
        String sql = "SELECT * FROM transactions WHERE account_id = ? ORDER BY timestamp DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            return mapRows(ps.executeQuery());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get transactions: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Transaction> findByAccountIdAndType(int accountId, TransactionType type) {
        String sql = "SELECT * FROM transactions WHERE account_id = ? AND type = ? ORDER BY timestamp DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, type.name());
            return mapRows(ps.executeQuery());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get transactions: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Transaction> findByAccountIdAndDateRange(int accountId, LocalDateTime from, LocalDateTime to) {
        String sql = "SELECT * FROM transactions WHERE account_id = ? AND timestamp BETWEEN ? AND ? ORDER BY timestamp DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setTimestamp(2, Timestamp.valueOf(from));
            ps.setTimestamp(3, Timestamp.valueOf(to));
            return mapRows(ps.executeQuery());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get transactions: " + e.getMessage(), e);
        }
    }

    private List<Transaction> mapRows(ResultSet rs) throws SQLException {
        List<Transaction> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        return list;
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        int empId = rs.getInt("initiated_by_employee_id");
        return new Transaction(
            rs.getInt("id"),
            rs.getInt("account_id"),
            TransactionType.valueOf(rs.getString("type")),
            rs.getBigDecimal("amount"),
            rs.getBigDecimal("balance_after"),
            rs.wasNull() ? null : empId,
            rs.getString("description"),
            rs.getTimestamp("timestamp").toLocalDateTime()
        );
    }
}
