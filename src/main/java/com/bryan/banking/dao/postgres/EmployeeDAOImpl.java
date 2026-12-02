package com.bryan.banking.dao.postgres;

import com.bryan.banking.exception.DataAccessException;

import com.bryan.banking.dao.interfaces.EmployeeDAO;
import com.bryan.banking.model.Employee;

import java.sql.*;
import java.util.Optional;

public class EmployeeDAOImpl implements EmployeeDAO {

    private final Connection connection;

    public EmployeeDAOImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Employee create(Employee employee) {
        String sql = "INSERT INTO employees (username, password_hash, full_name, email) VALUES (?, ?, ?, ?) RETURNING id, created_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, employee.getUsername());
            ps.setString(2, employee.getPasswordHash());
            ps.setString(3, employee.getFullName());
            ps.setString(4, employee.getEmail());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                employee.setId(rs.getInt("id"));
                employee.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
            }
            return employee;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create employee.", e);
        }
    }

    @Override
    public Optional<Employee> findById(int id) {
        String sql = "SELECT * FROM employees WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find employee.", e);
        }
    }

    @Override
    public Optional<Employee> findByUsername(String username) {
        String sql = "SELECT * FROM employees WHERE username = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find employee.", e);
        }
    }

    private Employee mapRow(ResultSet rs) throws SQLException {
        return new Employee(
            rs.getInt("id"),
            rs.getString("username"),
            rs.getString("password_hash"),
            rs.getString("full_name"),
            rs.getString("email"),
            rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
