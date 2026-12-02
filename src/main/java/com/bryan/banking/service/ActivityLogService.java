package com.bryan.banking.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import com.bryan.banking.dao.interfaces.LogDAO;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;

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

    public List<ActivityLog> getLogs(int accountId) {
        return logDAO.findByAccountId(accountId);
    }
    public List<ActivityLog> getLogsByEmployee(int empId) {
        return logDAO.findByEmployeeId(empId);
    }
    public List<ActivityLog> getLogsByAction(ActionType action) {
        return logDAO.findByActionType(action);
    }
    
    public List<ActivityLog> getLogsBetween(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }
        ZoneId zone = ZoneId.systemDefault();
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(zone).toInstant();
        return logDAO.findByDateRange(start, end);
    }

}