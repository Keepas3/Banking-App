package com.bryan.banking.dao;

import com.bryan.banking.dao.interfaces.LogDAO;

import java.util.ArrayList;
import java.util.List;

import com.bryan.banking.model.ActivityLog;

public class InMemoryLogDAO implements LogDAO {

    private final List<ActivityLog> logs = new ArrayList<>();

    @Override
    public ActivityLog save(ActivityLog log) {
        logs.add(log);
        return log;
    }

    @Override
    public List<ActivityLog> findByAccountId(int accountId) {
        return logs.stream()
                .filter(l -> l.getAccountId() != null && l.getAccountId() == accountId)
                .toList();
    }
}