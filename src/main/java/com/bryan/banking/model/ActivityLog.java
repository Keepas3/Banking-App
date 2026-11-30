package com.bryan.banking.model;

import java.time.Instant;

public final class ActivityLog {
    private final String id;
    private final int employeeId;
    private final ActionType actionType;
    private final Integer accountId;
    private final Integer customerId;
    private final String details;
    private final Instant timestamp;

    public ActivityLog(String id, int employeeId, ActionType actionType, Integer accountId,
                       Integer customerId, String details, Instant timestamp) {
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
    public int getEmployeeId() { 
        return employeeId; }
    public ActionType getActionType() { 
        return actionType; }
    public Integer getAccountId() { 
        return accountId; }
    public Integer getCustomerId() { 
        return customerId; }
    public String getDetails() { 
        return details; }
    public Instant getTimestamp() { 
        return timestamp; }
}