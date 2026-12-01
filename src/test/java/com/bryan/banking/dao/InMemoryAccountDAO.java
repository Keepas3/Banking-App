package com.bryan.banking.dao;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryAccountDAO implements AccountDAO {

    private final List<Account> store = new ArrayList<>();
    private int nextId = 1;

    @Override
    public Account create(Account account) {
        account.setId(nextId++);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(BigDecimal.ZERO);
        if (account.getCreatedAt() == null) {
            account.setCreatedAt(LocalDateTime.now());
        }
        store.add(copy(account));
        return account;
    }

    @Override
    public Optional<Account> findById(int id) {
        return store.stream().filter(a -> a.getId() == id).findFirst().map(this::copy);
    }

    @Override
    public List<Account> findByCustomerId(int customerId) {
        return store.stream()
            .filter(a -> a.getCustomerId() == customerId && a.getStatus() != AccountStatus.CLOSED)
            .map(this::copy)
            .toList();
    }

    @Override
    public void updateStatus(int accountId, AccountStatus status) {
        for (Account a : store) {
            if (a.getId() == accountId) {
                a.setStatus(status);
                return;
            }
        }
    }

    @Override
    public void updateBalance(int accountId, BigDecimal newBalance) {
        for (Account a : store) {
            if (a.getId() == accountId) {
                a.setBalance(newBalance);
                return;
            }
        }
    }

    @Override
    public void closeAccount(int accountId) {
        updateStatus(accountId, AccountStatus.CLOSED);
    }

    public List<Account> snapshot() {
        return store.stream().map(this::copy).toList();
    }

    public void restore(List<Account> snapshot) {
        store.clear();
        snapshot.forEach(a -> store.add(copy(a)));
    }

    private Account copy(Account a) {
        return new Account(a.getId(), a.getCustomerId(), a.getType(),
            a.getStatus(), a.getBalance(), a.getCreatedAt());
    }
}
