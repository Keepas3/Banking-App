package com.bryan.banking.service;

import java.math.BigDecimal;
import java.util.List;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.dao.interfaces.TransactionManager;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.AccountStatus;
import com.bryan.banking.model.AccountType;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.Customer;
import com.bryan.banking.model.Employee;
import com.bryan.banking.model.Transaction;
import com.bryan.banking.model.TransactionType;

public class AccountService {

    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;
    private final TransactionManager transactionManager;
    private final ActivityLogService logService;   // null = employee actions are not logged

    public AccountService(AccountDAO accountDAO, TransactionDAO transactionDAO, TransactionManager transactionManager) {
        this(accountDAO, transactionDAO, transactionManager, null);
    }

    public AccountService(AccountDAO accountDAO, TransactionDAO transactionDAO, TransactionManager transactionManager, ActivityLogService logService) {
        this.accountDAO = accountDAO;
        this.transactionDAO = transactionDAO;
        this.transactionManager = transactionManager;
        this.logService = logService;
    }

    public Account openAccount(Customer customer, AccountType type) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        if (type == null) throw new BankingException("Account type is required.");
        Account account = new Account();
        account.setCustomerId(customer.getId());
        account.setType(type);
        return accountDAO.create(account);
    }

    public List<Account> getAccounts(Customer customer) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        return accountDAO.findByCustomerId(customer.getId());
    }

    public List<Account> getAccounts(Employee employee, int customerId) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        List<Account> accounts = accountDAO.findByCustomerId(customerId);
        logAction(employee, ActionType.VIEW_CUSTOMER_ACCOUNTS, null, customerId,
            "Viewed the accounts of customer #" + customerId);
        return accounts;
    }

    public Account getAccount(Customer customer, int accountId) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        Account account = accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found: " + accountId));
        if (account.getCustomerId() != customer.getId()) {
            throw new BankingException("You do not own this account.");
        }
        return account;
    }

    public Account getAccount(Employee employee, int accountId) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        return accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found: " + accountId));
    }

    public void closeAccount(Customer customer, int accountId) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        Account account = getOwnedActiveAccount(customer.getId(), accountId);
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new BankingException("Account must have a zero balance before closing.");
        }
        accountDAO.closeAccount(accountId);
    }

    public Transaction deposit(Customer customer, int accountId, BigDecimal amount) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        validateAmount(amount);
        Account account = getOwnedActiveAccount(customer.getId(), accountId);

        return transactionManager.runInTransaction(() -> {
            BigDecimal newBalance = account.getBalance().add(amount);
            accountDAO.updateBalance(accountId, newBalance);
            return transactionDAO.create(
                buildTransaction(accountId, TransactionType.DEPOSIT, amount, newBalance, null, "Deposit"));
        });
    }

    public Transaction withdraw(Customer customer, int accountId, BigDecimal amount) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        validateAmount(amount);
        Account account = getOwnedActiveAccount(customer.getId(), accountId);

        if (account.getBalance().compareTo(amount) < 0) {
            throw new BankingException("Insufficient funds.");
        }

        return transactionManager.runInTransaction(() -> {
            BigDecimal newBalance = account.getBalance().subtract(amount);
            accountDAO.updateBalance(accountId, newBalance);
            return transactionDAO.create(
                buildTransaction(accountId, TransactionType.WITHDRAWAL, amount, newBalance, null, "Withdrawal"));
        });
    }

    public void transfer(Customer customer, int fromAccountId, int toAccountId, BigDecimal amount) {
        if (customer == null) throw new BankingException("Customer authentication required.");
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

        transactionManager.runInTransaction(() -> {
            BigDecimal fromBalance = from.getBalance().subtract(amount);
            BigDecimal toBalance = to.getBalance().add(amount);

            accountDAO.updateBalance(fromAccountId, fromBalance);
            accountDAO.updateBalance(toAccountId, toBalance);

            transactionDAO.create(buildTransaction(fromAccountId, TransactionType.TRANSFER_OUT, amount, fromBalance, null,
                "Transfer to account #" + toAccountId));
            transactionDAO.create(buildTransaction(toAccountId, TransactionType.TRANSFER_IN, amount, toBalance, null,
                "Transfer from account #" + fromAccountId));
            return null;
        });
    }

    public void freezeAccount(Employee employee, int accountId) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        Account account = accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found."));
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BankingException("Cannot freeze a closed account.");
        }
        if (account.getStatus() == AccountStatus.FROZEN) {
            throw new BankingException("Account is already frozen.");
        }
        accountDAO.updateStatus(accountId, AccountStatus.FROZEN);
        logAction(employee, ActionType.FREEZE_ACCOUNT, accountId, account.getCustomerId(), "Froze the account");
    }

    public void unfreezeAccount(Employee employee, int accountId, String note) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        if (note == null || note.isBlank()) throw new BankingException("A note explaining the outcome is required to unfreeze an account.");
        Account account = accountDAO.findById(accountId)
            .orElseThrow(() -> new BankingException("Account not found."));
        if (account.getStatus() != AccountStatus.FROZEN) {
            throw new BankingException("Account is not frozen.");
        }
        accountDAO.updateStatus(accountId, AccountStatus.ACTIVE);
        logAction(employee, ActionType.UNFREEZE_ACCOUNT, accountId, account.getCustomerId(),
            "Unfroze the account. Note: " + note.trim());
    }

    public Transaction wireTransfer(Employee employee, int fromAccountId, int toAccountId,
                                    BigDecimal amount, String note) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        validateAmount(amount);
        if (fromAccountId == toAccountId) throw new BankingException("Cannot wire transfer to the same account.");
        if (note == null || note.isBlank()) throw new BankingException("A note is required for wire transfers.");

        Account from = accountDAO.findById(fromAccountId)
            .orElseThrow(() -> new BankingException("Source account not found."));
        Account to = accountDAO.findById(toAccountId)
            .orElseThrow(() -> new BankingException("Destination account not found."));

        if (from.getStatus() != AccountStatus.ACTIVE) throw new BankingException("Source account is not active.");
        if (to.getStatus() != AccountStatus.ACTIVE) throw new BankingException("Destination account is not active.");
        if (from.getBalance().compareTo(amount) < 0) throw new BankingException("Insufficient funds.");

        Transaction result = transactionManager.runInTransaction(() -> {
            BigDecimal fromBalance = from.getBalance().subtract(amount);
            BigDecimal toBalance = to.getBalance().add(amount);

            accountDAO.updateBalance(fromAccountId, fromBalance);
            accountDAO.updateBalance(toAccountId, toBalance);

            Transaction wire = transactionDAO.create(buildTransaction(fromAccountId, TransactionType.WIRE_TRANSFER,
                amount, fromBalance, employee.getId(), note.trim()));
            transactionDAO.create(buildTransaction(toAccountId, TransactionType.TRANSFER_IN,
                amount, toBalance, employee.getId(), "Wire transfer from account #" + fromAccountId));
            return wire;
        });

        // Logged only AFTER the transfer is committed, so a MongoDB problem can never undo it.
        logAction(employee, ActionType.WIRE_TRANSFER, fromAccountId, from.getCustomerId(),
            "Wired $" + amount.toPlainString() + " from account #" + fromAccountId
                + " to account #" + toAccountId + ". Note: " + note.trim());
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

    /** Records an employee action. Does nothing if logging is not set up; never throws. */
    private void logAction(Employee employee, ActionType action, Integer accountId,
                           Integer customerId, String details) {
        if (logService != null) {
            logService.record(employee.getId(), action, accountId, customerId, details);
        }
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
