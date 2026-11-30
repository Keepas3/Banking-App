package com.bryan.records;

import java.time.Instant;
import java.util.List;

public final class AccountNote {
    private final String id;
    private final long accountId;
    private final long employeeId;
    private final String text;
    private final List<String> tags;
    private final Long relatedTransactionId;
    private final Instant createdAt;

    public AccountNote(long accountId, Instant createdAt, long employeeId, String id, Long relatedTransactionId, List<String> tags, String text) {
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

    public long getAccountId() {
        return accountId;
    }

    public long getEmployeeId() {
        return employeeId;
    }

    public String getText() {
        return text;
    }

    public List<String> getTags() {
        return tags;
    }

    public Long getRelatedTransactionId() {
        return relatedTransactionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    
}