package com.bryan.records;

import java.time.Instant;

public final class ActivityLog {
    private final String id;
    private final long employeeId;
    private final ActionType actionType;
    private final Long accountId;
    private final Long customerId;
    private final String details;
    private final Instant timestamp;

    public ActivityLog(String id, long employeeId, ActionType actionType, Long accountId,
                       Long customerId, String details, Instant timestamp) {
        this.id = id;
        this.employeeId = employeeId;
        this.actionType = actionType;
        this.accountId = accountId;
        this.customerId = customerId;
        this.details = details;
        this.timestamp = timestamp;
    }

    public String getId() { 
        return id; }
    public long getEmployeeId() { 
        return employeeId; }
    public ActionType getActionType() { 
        return actionType; }
    public Long getAccountId() { 
        return accountId; }
    public Long getCustomerId() { 
        return customerId; }
    public String getDetails() { 
        return details; }
    public Instant getTimestamp() { 
        return timestamp; }
}