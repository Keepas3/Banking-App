package com.bryan.banking.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.dao.interfaces.CustomerDAO;
import com.bryan.banking.dao.interfaces.EmployeeDAO;
import com.bryan.banking.dao.interfaces.TransactionDAO;
import com.bryan.banking.dao.interfaces.TransactionManager;
import com.bryan.banking.dao.mongo.LogDAOImpl;
import com.bryan.banking.dao.mongo.NoteDAOImpl;
import com.bryan.banking.dao.postgres.AccountDAOImpl;
import com.bryan.banking.dao.postgres.CustomerDAOImpl;
import com.bryan.banking.dao.postgres.EmployeeDAOImpl;
import com.bryan.banking.dao.postgres.JdbcTransactionManager;
import com.bryan.banking.dao.postgres.TransactionDAOImpl;
import com.bryan.banking.service.AccountService;
import com.bryan.banking.service.ActivityLogService;
import com.bryan.banking.service.AuthService;
import com.bryan.banking.service.NoteService;
import com.bryan.banking.service.TransactionService;
import com.mongodb.client.MongoDatabase;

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

    private final NoteService noteService;
    private final ActivityLogService activityLogService;

    public AppContext() throws SQLException {
        this.connection = DatabaseConnection.getConnection();

        this.customerDAO        = new CustomerDAOImpl(connection);
        this.employeeDAO        = new EmployeeDAOImpl(connection);
        this.accountDAO         = new AccountDAOImpl(connection);
        this.transactionDAO     = new TransactionDAOImpl(connection);
        this.transactionManager = new JdbcTransactionManager(connection);

        ActivityLogService logs = null;
        NoteService notes = null;
        try {
            MongoDatabase mongo = MongoConnection.getDatabase();
            logs = new ActivityLogService(new LogDAOImpl(mongo));
            notes = new NoteService(new NoteDAOImpl(mongo), logs, accountDAO);
        } catch (RuntimeException e) {
            System.err.println("Warning: MongoDB is unavailable, so notes and activity logs are turned off. "
                + e.getMessage());
        }
        this.activityLogService = logs;
        this.noteService = notes;

        this.authService = new AuthService(customerDAO, employeeDAO);
        this.accountService = new AccountService(accountDAO, transactionDAO, transactionManager, logs);
        this.transactionService = new TransactionService(transactionDAO, accountDAO);

        Properties config = DatabaseConnection.loadConfig();
        this.authService.ensureDefaultEmployee(
            "admin",
            DatabaseConnection.setting(config, "ADMIN_PASSWORD", "admin.password"),
            "Bank Admin",
            "admin@bankapp.local");
    }

    public AuthService getAuthService(){ 
        return authService; 
        }
    public AccountService getAccountService(){ 
        return accountService; 
        }
    public TransactionService getTransactionService() { 
        return transactionService; 
        }

    public NoteService getNoteService(){ 
        return noteService; }
    public ActivityLogService getActivityLogService() { 
        return activityLogService; }

    public void close() {
        DatabaseConnection.close();
        MongoConnection.close();
    }
}
