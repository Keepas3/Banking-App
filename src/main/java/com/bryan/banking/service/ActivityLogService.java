package com.bryan.banking.service;

import java.time.Instant;

import com.bryan.banking.dao.interfaces.LogDAO;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;

/** Records employee actions. A failed log write never breaks the action itself. */
public class ActivityLogService {

    private final LogDAO logDAO;

    public ActivityLogService(LogDAO logDAO) {
        this.logDAO = logDAO;
    }

    /** Returns false if the log could not be saved, so the caller can warn the employee. */
    public boolean record(int employeeId, ActionType action, Integer accountId,
                          Integer customerId, String details) {
        try {
            logDAO.save(new ActivityLog(null, employeeId, action, accountId,
                    customerId, details, Instant.now()));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}