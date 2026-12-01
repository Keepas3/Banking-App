package com.bryan.banking.dao.interfaces;

import java.time.Instant;
import java.util.List;

import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;
public interface LogDAO {

    ActivityLog save(ActivityLog log);

    List<ActivityLog> findByAccountId(int accountId);

    List<ActivityLog> findByEmployeeId(int employeeId);

    List<ActivityLog> findByActionType(ActionType actionType);

    List<ActivityLog> findByDateRange(Instant start, Instant end);
}