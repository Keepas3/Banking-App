package com.bryan.banking.dao;

import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.model.Transaction;
import com.bryan.banking.model.TransactionType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class InMemoryTransactionDAO implements TransactionDAO {

    private final List<Transaction> store = new ArrayList<>();
    private int nextId = 1;
    private boolean failOnCreate = false;

    public void setFailOnCreate(boolean failOnCreate) {
        this.failOnCreate = failOnCreate;
    }

    @Override
    public Transaction create(Transaction transaction) {
        if (failOnCreate) {
            throw new RuntimeException("Simulated DB write failure");
        }
        transaction.setId(nextId++);
        if (transaction.getTimestamp() == null) {
            transaction.setTimestamp(LocalDateTime.now());
        }
        store.add(copy(transaction));
        return transaction;
    }

    @Override
    public List<Transaction> findByAccountId(int accountId) {
        return store.stream()
            .filter(t -> t.getAccountId() == accountId)
            .sorted(Comparator.comparing(Transaction::getTimestamp).reversed()
                .thenComparing(Comparator.comparingInt(Transaction::getId).reversed()))
            .map(this::copy)
            .toList();
    }

    @Override
    public List<Transaction> findByAccountIdAndType(int accountId, TransactionType type) {
        return store.stream()
            .filter(t -> t.getAccountId() == accountId && t.getType() == type)
            .sorted(Comparator.comparing(Transaction::getTimestamp).reversed()
                .thenComparing(Comparator.comparingInt(Transaction::getId).reversed()))
            .map(this::copy)
            .toList();
    }

    @Override
    public List<Transaction> findByAccountIdAndDateRange(int accountId, LocalDateTime from, LocalDateTime to) {
        return store.stream()
            .filter(t -> t.getAccountId() == accountId
                      && !t.getTimestamp().isBefore(from)
                      && !t.getTimestamp().isAfter(to))
            .sorted(Comparator.comparing(Transaction::getTimestamp).reversed()
                .thenComparing(Comparator.comparingInt(Transaction::getId).reversed()))
            .map(this::copy)
            .toList();
    }

    public List<Transaction> snapshot() {
        return store.stream().map(this::copy).toList();
    }

    public void restore(List<Transaction> snapshot) {
        store.clear();
        snapshot.forEach(t -> store.add(copy(t)));
    }

    private Transaction copy(Transaction t) {
        return new Transaction(t.getId(), t.getAccountId(), t.getType(), t.getAmount(),
            t.getBalanceAfter(), t.getInitiatedByEmployeeId(), t.getDescription(), t.getTimestamp());
    }
}
