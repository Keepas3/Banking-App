package com.bryan.banking.dao;

import com.bryan.banking.dao.interfaces.EmployeeDAO;
import com.bryan.banking.model.Employee;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryEmployeeDAO implements EmployeeDAO {

    private final List<Employee> store = new ArrayList<>();
    private int nextId = 1;

    @Override
    public Employee create(Employee employee) {
        employee.setId(nextId++);
        if (employee.getCreatedAt() == null) {
            employee.setCreatedAt(LocalDateTime.now());
        }
        store.add(copy(employee));
        return employee;
    }

    @Override
    public Optional<Employee> findById(int id) {
        return store.stream().filter(e -> e.getId() == id).findFirst().map(this::copy);
    }

    @Override
    public Optional<Employee> findByUsername(String username) {
        return store.stream()
            .filter(e -> e.getUsername().equals(username))
            .findFirst()
            .map(this::copy);
    }

    private Employee copy(Employee e) {
        return new Employee(e.getId(), e.getUsername(), e.getPasswordHash(),
            e.getFullName(), e.getEmail(), e.getCreatedAt());
    }
}
