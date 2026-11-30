package com.bryan.rules;

import java.time.Instant;

import com.bryan.storage.LogData;
import com.bryan.records.ActionType;
import com.bryan.records.ActivityLog;

/** Records employee actions. A failed log write never breaks the action itself. */
public class ActivityLogService {

    private final LogData logData;

    public ActivityLogService(LogData logData) {
        this.logData = logData;
    }

    /** Returns false if the log could not be saved, so the caller can warn the employee. */
    public boolean record(long employeeId, ActionType action, Long accountId,
                          Long customerId, String details) {
        try {
            logData.save(new ActivityLog(null, employeeId, action, accountId,
                    customerId, details, Instant.now()));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}