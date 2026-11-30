package com.bryan.banking.service;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class AccountService {

    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;
    private final Connection connection;

    public AccountService(AccountDAO accountDAO, TransactionDAO transactionDAO, Connection connection) {
        this.accountDAO = accountDAO;
        this.transactionDAO = transactionDAO;
        this.connection = connection;
    }

    public Account openAccount(Customer customer, AccountType type) {
        Account account = new Account();
        account.setCustomerId(customer.getId());
        account.setType(type);
        return accountDAO.create(account);
    }

    public List<Account> getAccounts(Customer customer) {
        return accountDAO.findByCustomerId(customer.getId());
    }

    public Account getAccount(int accountId) {
        return accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found: " + accountId));
    }

    public void closeAccount(Customer customer, int accountId) {
        Account account = getOwnedActiveAccount(customer.getId(), accountId);
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new BankingException("Account must have a zero balance before closing.");
        }
        accountDAO.closeAccount(accountId);
    }

    public Transaction deposit(Customer customer, int accountId, BigDecimal amount) {
        validateAmount(amount);
        Account account = getOwnedActiveAccount(customer.getId(), accountId);

        BigDecimal newBalance = account.getBalance().add(amount);
        accountDAO.updateBalance(accountId, newBalance);

        return transactionDAO.create(buildTransaction(accountId, TransactionType.DEPOSIT, amount, newBalance, null, "Deposit"));
    }

    public Transaction withdraw(Customer customer, int accountId, BigDecimal amount) {
        validateAmount(amount);
        Account account = getOwnedActiveAccount(customer.getId(), accountId);

        if (account.getBalance().compareTo(amount) < 0) {
            throw new BankingException("Insufficient funds.");
        }

        BigDecimal newBalance = account.getBalance().subtract(amount);
        accountDAO.updateBalance(accountId, newBalance);

        return transactionDAO.create(buildTransaction(accountId, TransactionType.WITHDRAWAL, amount, newBalance, null, "Withdrawal"));
    }

    public void transfer(Customer customer, int fromAccountId, int toAccountId, BigDecimal amount) {
        validateAmount(amount);
        if (fromAccountId == toAccountId) throw new BankingException("Cannot transfer to the same account.");

        Account from = getOwnedActiveAccount(customer.getId(), fromAccountId);
        Account to = accountDAO.findById(toAccountId)
            .orElseThrow(() -> new BankingException("Destination account not found."));

        if (to.getStatus() != AccountStatus.ACTIVE) {
            throw new BankingException("Destination account is not active.");
        }
        if (from.getBalance().compareTo(amount) < 0) {
            throw new BankingException("Insufficient funds.");
        }

        try {
            connection.setAutoCommit(false);

            BigDecimal fromBalance = from.getBalance().subtract(amount);
            BigDecimal toBalance = to.getBalance().add(amount);

            accountDAO.updateBalance(fromAccountId, fromBalance);
            accountDAO.updateBalance(toAccountId, toBalance);

            transactionDAO.create(buildTransaction(fromAccountId, TransactionType.TRANSFER_OUT, amount, fromBalance, null,
                "Transfer to account #" + toAccountId));
            transactionDAO.create(buildTransaction(toAccountId, TransactionType.TRANSFER_IN, amount, toBalance, null,
                "Transfer from account #" + fromAccountId));

            connection.commit();
        } catch (Exception e) {
            try { connection.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            throw new BankingException("Transfer failed: " + e.getMessage());
        } finally {
            try { connection.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    public void freezeAccount(Employee employee, int accountId) {
        Account account = accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found."));
        if (account.getStatus() == AccountStatus.FROZEN) {
            throw new BankingException("Account is already frozen.");
        }
        accountDAO.updateStatus(accountId, AccountStatus.FROZEN);
    }

    public void unfreezeAccount(Employee employee, int accountId) {
        Account account = accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found."));
        if (account.getStatus() != AccountStatus.FROZEN) {
            throw new BankingException("Account is not frozen.");
        }
        accountDAO.updateStatus(accountId, AccountStatus.ACTIVE);
    }

    public Transaction wireTransfer(Employee employee, int fromAccountId, int toAccountId,
                                    BigDecimal amount, String note) {
        validateAmount(amount);
        if (note == null || note.isBlank()) throw new BankingException("A note is required for wire transfers.");

        Account from = accountDAO.findById(fromAccountId)
            .orElseThrow(() -> new BankingException("Source account not found."));
        Account to = accountDAO.findById(toAccountId)
            .orElseThrow(() -> new BankingException("Destination account not found."));

        if (from.getStatus() != AccountStatus.ACTIVE) throw new BankingException("Source account is not active.");
        if (to.getStatus() != AccountStatus.ACTIVE) throw new BankingException("Destination account is not active.");
        if (from.getBalance().compareTo(amount) < 0) throw new BankingException("Insufficient funds.");

        Transaction result;
        try {
            connection.setAutoCommit(false);

            BigDecimal fromBalance = from.getBalance().subtract(amount);
            BigDecimal toBalance = to.getBalance().add(amount);

            accountDAO.updateBalance(fromAccountId, fromBalance);
            accountDAO.updateBalance(toAccountId, toBalance);

            result = transactionDAO.create(buildTransaction(fromAccountId, TransactionType.WIRE_TRANSFER,
                amount, fromBalance, employee.getId(), note));
            transactionDAO.create(buildTransaction(toAccountId, TransactionType.TRANSFER_IN,
                amount, toBalance, employee.getId(), "Wire transfer from account #" + fromAccountId));

            connection.commit();
        } catch (Exception e) {
            try { connection.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            throw new BankingException("Wire transfer failed: " + e.getMessage());
        } finally {
            try { connection.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
        }
        return result;
    }

    private Account getOwnedActiveAccount(int customerId, int accountId) {
        Account account = accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found."));
        if (account.getCustomerId() != customerId) {
            throw new BankingException("You do not own this account.");
        }
        if (account.getStatus() == AccountStatus.FROZEN) {
            throw new BankingException("Account is frozen. Please contact the bank.");
        }
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BankingException("Account is closed.");
        }
        return account;
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingException("Amount must be greater than zero.");
        }
    }

    private Transaction buildTransaction(int accountId, TransactionType type, BigDecimal amount,
                                          BigDecimal balanceAfter, Integer employeeId, String description) {
        Transaction t = new Transaction();
        t.setAccountId(accountId);
        t.setType(type);
        t.setAmount(amount);
        t.setBalanceAfter(balanceAfter);
        t.setInitiatedByEmployeeId(employeeId);
        t.setDescription(description);
        return t;
    }
}
