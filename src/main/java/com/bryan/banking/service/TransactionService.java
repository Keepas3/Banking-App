package com.bryan.banking.service;

import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.model.Transaction;
import com.bryan.banking.model.TransactionType;

import java.time.LocalDateTime;
import java.util.List;

public class TransactionService {

    private final TransactionDAO transactionDAO;

    public TransactionService(TransactionDAO transactionDAO) {
        this.transactionDAO = transactionDAO;
    }

    public List<Transaction> getHistory(int accountId) {
        return transactionDAO.findByAccountId(accountId);
    }

    public List<Transaction> getHistoryByType(int accountId, TransactionType type) {
        return transactionDAO.findByAccountIdAndType(accountId, type);
    }

    public List<Transaction> getHistoryByDateRange(int accountId, LocalDateTime from, LocalDateTime to) {
        if (from.isAfter(to)) throw new IllegalArgumentException("Start date must be before end date.");
        return transactionDAO.findByAccountIdAndDateRange(accountId, from, to);
    }
}
