package com.bryan.banking.dao;

import com.bryan.banking.dao.interfaces.CustomerDAO;
import com.bryan.banking.model.Customer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryCustomerDAO implements CustomerDAO {

    private final List<Customer> store = new ArrayList<>();
    private int nextId = 1;

    @Override
    public Customer create(Customer customer) {
        customer.setId(nextId++);
        if (customer.getCreatedAt() == null) {
            customer.setCreatedAt(LocalDateTime.now());
        }
        store.add(copy(customer));
        return customer;
    }

    @Override
    public Optional<Customer> findById(int id) {
        return store.stream().filter(c -> c.getId() == id).findFirst().map(this::copy);
    }

    @Override
    public Optional<Customer> findByUsername(String username) {
        return store.stream()
            .filter(c -> c.getUsername().equals(username))
            .findFirst()
            .map(this::copy);
    }

    @Override
    public Optional<Customer> findByEmail(String email) {
        return store.stream()
            .filter(c -> c.getEmail().equalsIgnoreCase(email))
            .findFirst()
            .map(this::copy);
    }

    @Override
    public List<Customer> search(String query) {
        String q = query.toLowerCase();
        return store.stream()
            .filter(c -> c.getUsername().toLowerCase().contains(q)
                      || c.getFullName().toLowerCase().contains(q)
                      || c.getEmail().toLowerCase().contains(q))
            .map(this::copy)
            .toList();
    }

    @Override
    public void updateProfile(Customer customer) {
        for (int i = 0; i < store.size(); i++) {
            if (store.get(i).getId() == customer.getId()) {
                store.set(i, copy(customer));
                return;
            }
        }
    }

    @Override
    public void updatePassword(int customerId, String newPasswordHash) {
        for (Customer c : store) {
            if (c.getId() == customerId) {
                c.setPasswordHash(newPasswordHash);
                return;
            }
        }
    }

    private Customer copy(Customer c) {
        return new Customer(c.getId(), c.getUsername(), c.getPasswordHash(),
            c.getFullName(), c.getEmail(), c.getPhone(), c.getCreatedAt());
    }
}
