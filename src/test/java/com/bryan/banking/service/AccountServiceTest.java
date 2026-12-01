package com.bryan.banking.service;

import com.bryan.banking.dao.InMemoryAccountDAO;
import com.bryan.banking.dao.InMemoryTransactionDAO;
import com.bryan.banking.dao.interfaces.TransactionManager;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccountServiceTest {

    private InMemoryAccountDAO accountDAO;
    private InMemoryTransactionDAO transactionDAO;
    private AccountService accountService;
    private Customer alice;
    private Customer bob;
    private Employee employee;

    @BeforeEach
    void setUp() {
        accountDAO = new InMemoryAccountDAO();
        transactionDAO = new InMemoryTransactionDAO();

        TransactionManager txManager = new TransactionManager() {
            @Override
            public <T> T runInTransaction(java.util.function.Supplier<T> work) {
                List<Account> accountSnap = accountDAO.snapshot();
                List<Transaction> txSnap = transactionDAO.snapshot();
                try {
                    return work.get();
                } catch (RuntimeException e) {
                    accountDAO.restore(accountSnap);
                    transactionDAO.restore(txSnap);
                    throw e;
                }
            }
        };

        accountService = new AccountService(accountDAO, transactionDAO, txManager);
        alice = new Customer(1, "alice", "hash", "Alice", "alice@example.com", null, LocalDateTime.now());
        bob = new Customer(2, "bob", "hash", "Bob", "bob@example.com", null, LocalDateTime.now());
        employee = new Employee(10, "emp1", "hash", "Emp One", "emp1@bank.com", LocalDateTime.now());
    }

    @Test
    void openCheckingAndSavingsAccounts() {
        Account checking = accountService.openAccount(alice, AccountType.CHECKING);
        Account savings = accountService.openAccount(alice, AccountType.SAVINGS);

        assertEquals(AccountType.CHECKING, checking.getType());
        assertEquals(AccountStatus.ACTIVE, checking.getStatus());
        assertEquals(BigDecimal.ZERO, checking.getBalance());
        assertEquals(2, accountService.getAccounts(alice).size());
        assertEquals(AccountType.SAVINGS, savings.getType());
    }

    @Test
    void depositAndWithdrawUpdateBalanceAndRecordTransactions() {
        Account acc = accountService.openAccount(alice, AccountType.CHECKING);

        Transaction dep = accountService.deposit(alice, acc.getId(), new BigDecimal("250.00"));
        assertEquals(new BigDecimal("250.00"), dep.getBalanceAfter());

        Transaction wdr = accountService.withdraw(alice, acc.getId(), new BigDecimal("100.00"));
        assertEquals(new BigDecimal("150.00"), wdr.getBalanceAfter());
        assertEquals(new BigDecimal("150.00"), accountService.getAccount(alice, acc.getId()).getBalance());
        assertEquals(2, transactionDAO.findByAccountId(acc.getId()).size());
    }

    @Test
    void withdrawRejectsOverdraftAndNonPositiveAmounts() {
        Account acc = accountService.openAccount(alice, AccountType.CHECKING);
        accountService.deposit(alice, acc.getId(), new BigDecimal("50.00"));

        assertThrows(BankingException.class, () ->
            accountService.withdraw(alice, acc.getId(), new BigDecimal("50.01")));
        assertThrows(BankingException.class, () ->
            accountService.deposit(alice, acc.getId(), BigDecimal.ZERO));
        assertThrows(BankingException.class, () ->
            accountService.withdraw(alice, acc.getId(), new BigDecimal("-10")));
    }

    @Test
    void rejectsOperationsOnAnotherCustomersAccount() {
        Account aliceAcc = accountService.openAccount(alice, AccountType.CHECKING);
        accountService.deposit(alice, aliceAcc.getId(), new BigDecimal("100.00"));

        assertThrows(BankingException.class, () ->
            accountService.deposit(bob, aliceAcc.getId(), new BigDecimal("20.00")));
        assertThrows(BankingException.class, () ->
            accountService.withdraw(bob, aliceAcc.getId(), new BigDecimal("20.00")));
        assertThrows(BankingException.class, () ->
            accountService.getAccount(bob, aliceAcc.getId()));
    }

    @Test
    void closeAccountRequiresZeroBalance() {
        Account acc = accountService.openAccount(alice, AccountType.SAVINGS);
        accountService.deposit(alice, acc.getId(), new BigDecimal("10.00"));

        assertThrows(BankingException.class, () -> accountService.closeAccount(alice, acc.getId()));

        accountService.withdraw(alice, acc.getId(), new BigDecimal("10.00"));
        accountService.closeAccount(alice, acc.getId());

        assertTrue(accountService.getAccounts(alice).isEmpty());
        assertThrows(BankingException.class, () ->
            accountService.deposit(alice, acc.getId(), new BigDecimal("5.00")));
    }

    @Test
    void transferMovesMoneyAtomicallyAndRecordsBothSides() {
        Account from = accountService.openAccount(alice, AccountType.CHECKING);
        Account to = accountService.openAccount(bob, AccountType.CHECKING);
        accountService.deposit(alice, from.getId(), new BigDecimal("300.00"));

        accountService.transfer(alice, from.getId(), to.getId(), new BigDecimal("125.00"));

        assertEquals(new BigDecimal("175.00"), accountService.getAccount(alice, from.getId()).getBalance());
        assertEquals(new BigDecimal("125.00"), accountService.getAccount(bob, to.getId()).getBalance());
        assertEquals(TransactionType.TRANSFER_OUT, transactionDAO.findByAccountId(from.getId()).get(0).getType());
        assertEquals(TransactionType.TRANSFER_IN, transactionDAO.findByAccountId(to.getId()).get(0).getType());
    }

    @Test
    void transferRollsBackBalancesIfTransactionLogFails() {
        Account from = accountService.openAccount(alice, AccountType.CHECKING);
        Account to = accountService.openAccount(bob, AccountType.CHECKING);
        accountService.deposit(alice, from.getId(), new BigDecimal("200.00"));

        transactionDAO.setFailOnCreate(true);

        assertThrows(RuntimeException.class, () ->
            accountService.transfer(alice, from.getId(), to.getId(), new BigDecimal("100.00")));

        assertEquals(new BigDecimal("200.00"), accountService.getAccount(alice, from.getId()).getBalance());
        assertEquals(new BigDecimal("0"), accountService.getAccount(bob, to.getId()).getBalance());
    }

    @Test
    void frozenAccountBlocksCustomerMoneyMovementWithClearMessage() {
        Account acc = accountService.openAccount(alice, AccountType.CHECKING);
        Account dest = accountService.openAccount(bob, AccountType.CHECKING);
        accountService.deposit(alice, acc.getId(), new BigDecimal("100.00"));

        accountService.freezeAccount(employee, acc.getId());

        BankingException ex = assertThrows(BankingException.class, () ->
            accountService.withdraw(alice, acc.getId(), new BigDecimal("10.00")));
        assertTrue(ex.getMessage().toLowerCase().contains("frozen"));

        assertThrows(BankingException.class, () ->
            accountService.transfer(alice, acc.getId(), dest.getId(), new BigDecimal("10.00")));

        assertThrows(BankingException.class, () ->
            accountService.unfreezeAccount(employee, acc.getId(), "   "));

        accountService.unfreezeAccount(employee, acc.getId(), "Verified customer identity");
        accountService.withdraw(alice, acc.getId(), new BigDecimal("10.00"));
        assertEquals(new BigDecimal("90.00"), accountService.getAccount(alice, acc.getId()).getBalance());
    }

    @Test
    void wireTransferRequiresEmployeeAndNote() {
        Account from = accountService.openAccount(alice, AccountType.CHECKING);
        Account to = accountService.openAccount(bob, AccountType.CHECKING);
        accountService.deposit(alice, from.getId(), new BigDecimal("500.00"));

        assertThrows(BankingException.class, () ->
            accountService.wireTransfer(null, from.getId(), to.getId(), new BigDecimal("100.00"), "Customer request"));
        assertThrows(BankingException.class, () ->
            accountService.wireTransfer(employee, from.getId(), to.getId(), new BigDecimal("100.00"), "  "));

        Transaction wire = accountService.wireTransfer(
            employee, from.getId(), to.getId(), new BigDecimal("200.00"), "Customer wire request");

        assertEquals(TransactionType.WIRE_TRANSFER, wire.getType());
        assertEquals(employee.getId(), wire.getInitiatedByEmployeeId());
        assertEquals(new BigDecimal("300.00"), accountService.getAccount(alice, from.getId()).getBalance());
        assertEquals(new BigDecimal("200.00"), accountService.getAccount(bob, to.getId()).getBalance());
    }

    @Test
    void employeeRoleRequiredForEmployeeOnlyAccountActions() {
        Account acc = accountService.openAccount(alice, AccountType.CHECKING);

        assertThrows(BankingException.class, () -> accountService.freezeAccount(null, acc.getId()));
        assertThrows(BankingException.class, () -> accountService.getAccounts((Employee) null, alice.getId()));
        assertThrows(BankingException.class, () -> accountService.getAccount((Employee) null, acc.getId()));
    }
}
