package com.bryan.banking.dao.interfaces;

import java.util.List;

import com.bryan.banking.model.ActivityLog;

public interface LogDAO {

    ActivityLog save(ActivityLog log);

    List<ActivityLog> findByAccountId(int accountId);
}