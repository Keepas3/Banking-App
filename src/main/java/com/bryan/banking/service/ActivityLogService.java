package com.bryan.banking.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import com.bryan.banking.dao.interfaces.LogDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;
import com.bryan.banking.model.Employee;

public class ActivityLogService {

    private final LogDAO logDAO;
    private boolean failureNotReported;

    public ActivityLogService(LogDAO logDAO) {
        this.logDAO = logDAO;
    }

    public boolean record(int employeeId, ActionType action, Integer accountId,
                          Integer customerId, String details) {
        try {
            logDAO.save(new ActivityLog(null, employeeId, action, accountId,
                    customerId, details, Instant.now()));
            return true;
        } catch (RuntimeException e) {
            failureNotReported = true;
            return false;
        }
    }

    public boolean takeFailure() {
        boolean failed = failureNotReported;
        failureNotReported = false;
        return failed;
    }

    public List<ActivityLog> getLogs(Employee employee, int accountId) {
        requireEmployee(employee);
        return logDAO.findByAccountId(accountId);
    }

    public List<ActivityLog> getLogsByEmployee(Employee employee, int actorId) {
        requireEmployee(employee);
        return logDAO.findByEmployeeId(actorId);
    }

    public List<ActivityLog> getLogsByAction(Employee employee, ActionType action) {
        requireEmployee(employee);
        return logDAO.findByActionType(action);
    }

    public List<ActivityLog> getLogsBetween(Employee employee, LocalDate from, LocalDate to) {
        requireEmployee(employee);
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }
        ZoneId zone = ZoneId.systemDefault();
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(zone).toInstant();
        return logDAO.findByDateRange(start, end);
    }

    private void requireEmployee(Employee employee) {
        if (employee == null) {
            throw new BankingException("Employee authorization required.");
        }
    }
}
