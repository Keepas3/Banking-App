package com.bryan.banking.dao.postgres;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.AccountStatus;
import com.bryan.banking.model.AccountType;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AccountDAOImpl implements AccountDAO {

    private final Connection connection;

    public AccountDAOImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Account create(Account account) {
        String sql = "INSERT INTO accounts (customer_id, type, status, balance) VALUES (?, ?, ?, ?) RETURNING id, created_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, account.getCustomerId());
            ps.setString(2, account.getType().name());
            ps.setString(3, AccountStatus.ACTIVE.name());
            ps.setBigDecimal(4, BigDecimal.ZERO);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                account.setId(rs.getInt("id"));
                account.setStatus(AccountStatus.ACTIVE);
                account.setBalance(BigDecimal.ZERO);
                account.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
            }
            return account;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create account: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Account> findById(int id) {
        String sql = "SELECT * FROM accounts WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find account: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Account> findByCustomerId(int customerId) {
        String sql = "SELECT * FROM accounts WHERE customer_id = ? AND status != 'CLOSED' ORDER BY created_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ResultSet rs = ps.executeQuery();
            List<Account> accounts = new ArrayList<>();
            while (rs.next()) accounts.add(mapRow(rs));
            return accounts;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find accounts: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateStatus(int accountId, AccountStatus status) {
        String sql = "UPDATE accounts SET status = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, accountId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update account status: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateBalance(int accountId, BigDecimal newBalance) {
        String sql = "UPDATE accounts SET balance = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setBigDecimal(1, newBalance);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update balance: " + e.getMessage(), e);
        }
    }

    @Override
    public void closeAccount(int accountId) {
        updateStatus(accountId, AccountStatus.CLOSED);
    }

    private Account mapRow(ResultSet rs) throws SQLException {
        return new Account(
            rs.getInt("id"),
            rs.getInt("customer_id"),
            AccountType.valueOf(rs.getString("type")),
            AccountStatus.valueOf(rs.getString("status")),
            rs.getBigDecimal("balance"),
            rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
