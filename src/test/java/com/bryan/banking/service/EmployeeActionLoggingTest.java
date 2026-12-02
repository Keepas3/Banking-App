package com.bryan.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bryan.banking.dao.InMemoryAccountDAO;
import com.bryan.banking.dao.InMemoryLogDAO;
import com.bryan.banking.dao.InMemoryTransactionDAO;
import com.bryan.banking.dao.interfaces.TransactionManager;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.AccountType;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;
import com.bryan.banking.model.Customer;
import com.bryan.banking.model.Employee;

/** Checks that employee actions are logged, and that a failed log never undoes banking. */
class EmployeeActionLoggingTest {

    private InMemoryAccountDAO accountDAO;
    private InMemoryLogDAO logDAO;
    private ActivityLogService logService;
    private AccountService accountService;
    private Customer alice;
    private Employee employee;
    private Account from;
    private Account to;

    @BeforeEach
    void setUp() {
        accountDAO = new InMemoryAccountDAO();
        InMemoryTransactionDAO transactionDAO = new InMemoryTransactionDAO();
        TransactionManager simpleManager = new TransactionManager() {
            @Override
            public <T> T runInTransaction(Supplier<T> work) {
                return work.get();
            }
        };
        logDAO = new InMemoryLogDAO();
        logService = new ActivityLogService(logDAO);
        accountService = new AccountService(accountDAO, transactionDAO, simpleManager, logService);

        alice = new Customer(1, "alice", "hash", "Alice", "alice@example.com", null, LocalDateTime.now());
        employee = new Employee(10, "emp1", "hash", "Emp One", "emp1@bank.com", LocalDateTime.now());

        from = accountService.openAccount(alice, AccountType.CHECKING);
        to = accountService.openAccount(alice, AccountType.SAVINGS);
        accountService.deposit(alice, from.getId(), new BigDecimal("100.00"));
    }

    @Test
    void wireTransferIsLoggedWithEmployeeAccountAndNote() {
        accountService.wireTransfer(employee, from.getId(), to.getId(), new BigDecimal("40.00"), "Customer request");

        List<ActivityLog> logs = logDAO.findByEmployeeId(10);
        assertEquals(1, logs.size());
        assertEquals(ActionType.WIRE_TRANSFER, logs.get(0).getActionType());
        assertEquals(from.getId(), logs.get(0).getAccountId());
        assertEquals(1, logs.get(0).getCustomerId());
        assertTrue(logs.get(0).getDetails().contains("Customer request"));
    }

    @Test
    void freezeAndUnfreezeAreLogged() {
        accountService.freezeAccount(employee, from.getId());
        accountService.unfreezeAccount(employee, from.getId(), "Identity confirmed");

        List<ActivityLog> logs = logDAO.findByAccountId(from.getId());
        assertEquals(2, logs.size());
        assertEquals(1, logDAO.findByActionType(ActionType.FREEZE_ACCOUNT).size());
        ActivityLog unfreeze = logDAO.findByActionType(ActionType.UNFREEZE_ACCOUNT).get(0);
        assertTrue(unfreeze.getDetails().contains("Identity confirmed"));
    }

    @Test
    void viewingACustomersAccountsIsLogged() {
        accountService.getAccounts(employee, 1);

        List<ActivityLog> logs = logDAO.findByActionType(ActionType.VIEW_CUSTOMER_ACCOUNTS);
        assertEquals(1, logs.size());
        assertEquals(1, logs.get(0).getCustomerId());
        assertEquals(10, logs.get(0).getEmployeeId());
    }

    @Test
    void customerActionsAndRejectedEmployeeActionsAreNotLogged() {
        accountService.deposit(alice, from.getId(), new BigDecimal("5.00"));
        accountService.getAccounts(alice);
        assertThrows(BankingException.class, () -> accountService.wireTransfer(
                employee, from.getId(), to.getId(), new BigDecimal("1.00"), " "));

        assertEquals(0, logDAO.findByEmployeeId(10).size());
        assertFalse(logService.takeFailure());
    }

    @Test
    void failedLogSaveDoesNotUndoTheWireTransfer() {
        InMemoryLogDAO brokenLogs = new InMemoryLogDAO() {
            @Override
            public ActivityLog save(ActivityLog log) {
                throw new RuntimeException("MongoDB is down");
            }
        };
        ActivityLogService brokenService = new ActivityLogService(brokenLogs);
        AccountService service = new AccountService(accountDAO, new InMemoryTransactionDAO(),
                new TransactionManager() {
                    @Override
                    public <T> T runInTransaction(Supplier<T> work) {
                        return work.get();
                    }
                }, brokenService);

        service.wireTransfer(employee, from.getId(), to.getId(), new BigDecimal("40.00"), "Customer request");

        assertEquals(new BigDecimal("60.00"), accountDAO.findById(from.getId()).get().getBalance());
        assertEquals(new BigDecimal("40.00"), accountDAO.findById(to.getId()).get().getBalance());
        assertTrue(brokenService.takeFailure());
        assertFalse(brokenService.takeFailure());   // the warning is reported only once
    }
}
