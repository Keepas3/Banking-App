package com.bryan.banking.dao;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.bryan.banking.dao.interfaces.LogDAO;
import com.bryan.banking.model.ActionType;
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
    @Override 
    public List<ActivityLog> findByEmployeeId(int e) {
        return logs.stream().filter(l -> l.getEmployeeId() == e).toList();
    }
    
    @Override
    public List<ActivityLog> findByActionType(ActionType actionType) {
        return logs.stream().filter(l -> l.getActionType() == actionType).toList();
    }

    @Override
    public List<ActivityLog> findByDateRange(Instant start, Instant end) {
        return logs.stream()
                .filter(l -> !l.getTimestamp().isBefore(start) && l.getTimestamp().isBefore(end))
                .toList();
    }
}