package com.bryan.banking.service;

import java.time.LocalDateTime;
import java.util.List;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.Customer;
import com.bryan.banking.model.Employee;
import com.bryan.banking.model.Transaction;
import com.bryan.banking.model.TransactionType;

public class TransactionService {

    private final TransactionDAO transactionDAO;
    private final AccountDAO accountDAO;

    public TransactionService(TransactionDAO transactionDAO, AccountDAO accountDAO) {
        this.transactionDAO = transactionDAO;
        this.accountDAO = accountDAO;
    }

    public List<Transaction> getCustomerHistory(Customer customer, int accountId) {
        verifyOwnership(customer, accountId);
        return transactionDAO.findByAccountId(accountId);
    }

    public List<Transaction> getCustomerHistoryByType(Customer customer, int accountId, TransactionType type) {
        verifyOwnership(customer, accountId);
        if (type == null) throw new BankingException("Transaction type is required.");
        return transactionDAO.findByAccountIdAndType(accountId, type);
    }

    public List<Transaction> getCustomerHistoryByDateRange(Customer customer, int accountId,
                                                           LocalDateTime from, LocalDateTime to) {
        verifyOwnership(customer, accountId);
        validateDateRange(from, to);
        return transactionDAO.findByAccountIdAndDateRange(accountId, from, to);
    }

    public List<Transaction> getHistory(Employee employee, int accountId) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found: " + accountId));
        return transactionDAO.findByAccountId(accountId);
    }

    public Transaction getTransaction(Employee employee, int accountId, int transactionId) {
        return getHistory(employee, accountId).stream()
            .filter(t -> t.getId() == transactionId)
            .findFirst()
            .orElseThrow(() -> new BankingException(
                "Transaction #" + transactionId + " does not belong to account #" + accountId + "."));
    }

    public List<Transaction> getHistoryByType(Employee employee, int accountId, TransactionType type) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        if (type == null) throw new BankingException("Transaction type is required.");
        accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found: " + accountId));
        return transactionDAO.findByAccountIdAndType(accountId, type);
    }

    public List<Transaction> getHistoryByDateRange(Employee employee, int accountId, LocalDateTime from, LocalDateTime to) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        validateDateRange(from, to);
        accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found: " + accountId));
        return transactionDAO.findByAccountIdAndDateRange(accountId, from, to);
    }

    private void verifyOwnership(Customer customer, int accountId) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        Account account = accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found: " + accountId));
        if (account.getCustomerId() != customer.getId()) {
            throw new BankingException("You do not own this account.");
        }
    }

    private void validateDateRange(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) throw new BankingException("Start and end dates are required.");
        if (from.isAfter(to)) throw new BankingException("Start date must be before end date.");
    }
}
