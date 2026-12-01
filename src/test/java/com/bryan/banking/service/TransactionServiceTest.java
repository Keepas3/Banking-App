package com.bryan.banking.service;

import com.bryan.banking.dao.InMemoryAccountDAO;
import com.bryan.banking.dao.InMemoryTransactionDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransactionServiceTest {

    private InMemoryAccountDAO accountDAO;
    private InMemoryTransactionDAO transactionDAO;
    private TransactionService transactionService;
    private Customer alice;
    private Customer bob;
    private Employee employee;
    private Account aliceAccount;

    @BeforeEach
    void setUp() {
        accountDAO = new InMemoryAccountDAO();
        transactionDAO = new InMemoryTransactionDAO();
        transactionService = new TransactionService(transactionDAO, accountDAO);

        alice = new Customer(1, "alice", "hash", "Alice", "alice@example.com", null, LocalDateTime.now());
        bob = new Customer(2, "bob", "hash", "Bob", "bob@example.com", null, LocalDateTime.now());
        employee = new Employee(10, "emp1", "hash", "Emp One", "emp1@bank.com", LocalDateTime.now());

        aliceAccount = new Account();
        aliceAccount.setCustomerId(alice.getId());
        aliceAccount.setType(AccountType.CHECKING);
        accountDAO.create(aliceAccount);

        transactionDAO.create(new Transaction(0, aliceAccount.getId(), TransactionType.DEPOSIT,
            new BigDecimal("100.00"), new BigDecimal("100.00"), null, "Initial deposit",
            LocalDateTime.of(2026, 11, 1, 10, 0)));
        transactionDAO.create(new Transaction(0, aliceAccount.getId(), TransactionType.WITHDRAWAL,
            new BigDecimal("25.00"), new BigDecimal("75.00"), null, "ATM",
            LocalDateTime.of(2026, 11, 10, 14, 0)));
        transactionDAO.create(new Transaction(0, aliceAccount.getId(), TransactionType.DEPOSIT,
            new BigDecimal("50.00"), new BigDecimal("125.00"), null, "Payroll",
            LocalDateTime.of(2026, 11, 20, 9, 0)));
    }

    @Test
    void customerCanViewAndFilterOwnAccountHistory() {
        List<Transaction> all = transactionService.getCustomerHistory(alice, aliceAccount.getId());
        assertEquals(3, all.size());
        assertEquals(new BigDecimal("50.00"), all.get(0).getAmount()); // newest first

        List<Transaction> deposits = transactionService.getCustomerHistoryByType(
            alice, aliceAccount.getId(), TransactionType.DEPOSIT);
        assertEquals(2, deposits.size());

        List<Transaction> ranged = transactionService.getCustomerHistoryByDateRange(
            alice, aliceAccount.getId(),
            LocalDateTime.of(2026, 11, 5, 0, 0),
            LocalDateTime.of(2026, 11, 15, 23, 59));
        assertEquals(1, ranged.size());
        assertEquals(TransactionType.WITHDRAWAL, ranged.get(0).getType());
    }

    @Test
    void customerCannotViewAnotherCustomersAccountHistory() {
        assertThrows(BankingException.class, () ->
            transactionService.getCustomerHistory(bob, aliceAccount.getId()));
        assertThrows(BankingException.class, () ->
            transactionService.getCustomerHistoryByType(bob, aliceAccount.getId(), TransactionType.DEPOSIT));
        assertThrows(BankingException.class, () ->
            transactionService.getCustomerHistoryByDateRange(bob, aliceAccount.getId(),
                LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 11, 30, 23, 59)));
    }

    @Test
    void rejectsInvalidDateRange() {
        assertThrows(BankingException.class, () ->
            transactionService.getCustomerHistoryByDateRange(
                alice, aliceAccount.getId(),
                LocalDateTime.of(2026, 11, 20, 0, 0),
                LocalDateTime.of(2026, 11, 10, 0, 0)));
    }

    @Test
    void employeeCanViewHistoryAndRequiresEmployeeRole() {
        assertEquals(3, transactionService.getHistory(employee, aliceAccount.getId()).size());
        assertThrows(BankingException.class, () -> transactionService.getHistory(null, aliceAccount.getId()));
    }
}
