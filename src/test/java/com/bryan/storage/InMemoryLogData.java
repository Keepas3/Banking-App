package com.bryan.storage;

import java.util.ArrayList;
import java.util.List;

import com.bryan.records.ActivityLog;

public class InMemoryLogData implements LogData {

    private final List<ActivityLog> logs = new ArrayList<>();

    @Override
    public ActivityLog save(ActivityLog log) {
        logs.add(log);
        return log;
    }

    @Override
    public List<ActivityLog> findByAccountId(long accountId) {
        return logs.stream()
                .filter(l -> l.getAccountId() != null && l.getAccountId() == accountId)
                .toList();
    }
}