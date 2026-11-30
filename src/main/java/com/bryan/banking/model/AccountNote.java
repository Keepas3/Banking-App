package com.bryan.banking.model;

import java.time.Instant;
import java.util.List;

public final class AccountNote {
    private final String id;
    private final int accountId;
    private final int employeeId;
    private final String text;
    private final List<String> tags;
    private final Integer relatedTransactionId;
    private final Instant createdAt;

    public AccountNote(int accountId, Instant createdAt, int employeeId, String id, Integer relatedTransactionId, List<String> tags, String text) {
        this.accountId = accountId;
        this.createdAt = createdAt;
        this.employeeId = employeeId;
        this.id = id;
        this.relatedTransactionId = relatedTransactionId;
        this.tags = tags;
        this.text = text;
    }

    public String getId() {
        return id;
    }

    public int getAccountId() {
        return accountId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public String getText() {
        return text;
    }

    public List<String> getTags() {
        return tags;
    }

    public Integer getRelatedTransactionId() {
        return relatedTransactionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    
}