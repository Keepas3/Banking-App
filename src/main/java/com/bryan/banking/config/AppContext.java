package com.bryan.banking.config;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.dao.interfaces.CustomerDAO;
import com.bryan.banking.dao.interfaces.EmployeeDAO;
import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.dao.interfaces.TransactionManager;
import com.bryan.banking.dao.postgres.AccountDAOImpl;
import com.bryan.banking.dao.postgres.CustomerDAOImpl;
import com.bryan.banking.dao.postgres.EmployeeDAOImpl;
import com.bryan.banking.dao.postgres.JdbcTransactionManager;
import com.bryan.banking.dao.postgres.TransactionDAOImpl;
import com.bryan.banking.service.AccountService;
import com.bryan.banking.service.AuthService;
import com.bryan.banking.service.TransactionService;

import java.sql.Connection;
import java.sql.SQLException;

public class AppContext {

    private final Connection connection;

    private final CustomerDAO customerDAO;
    private final EmployeeDAO employeeDAO;
    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;
    private final TransactionManager transactionManager;

    private final AuthService authService;
    private final AccountService accountService;
    private final TransactionService transactionService;

    public AppContext() throws SQLException {
        this.connection = DatabaseConnection.getConnection();

        this.customerDAO        = new CustomerDAOImpl(connection);
        this.employeeDAO        = new EmployeeDAOImpl(connection);
        this.accountDAO         = new AccountDAOImpl(connection);
        this.transactionDAO     = new TransactionDAOImpl(connection);
        this.transactionManager = new JdbcTransactionManager(connection);

        this.authService        = new AuthService(customerDAO, employeeDAO);
        this.accountService     = new AccountService(accountDAO, transactionDAO, transactionManager);
        this.transactionService = new TransactionService(transactionDAO, accountDAO);

        this.authService.ensureDefaultEmployee("admin", "admin123", "Bank Admin", "admin@bankapp.local");
    }

    public AuthService getAuthService()               { return authService; }
    public AccountService getAccountService()         { return accountService; }
    public TransactionService getTransactionService() { return transactionService; }

    public void close() {
        DatabaseConnection.close();
    }
}
