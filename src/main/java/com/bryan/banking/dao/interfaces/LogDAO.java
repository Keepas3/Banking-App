package com.bryan.banking.dao.interfaces;

import java.util.List;

import com.bryan.banking.model.ActivityLog;

/** DAO interface for activity logs. */
public interface LogDAO {

    ActivityLog save(ActivityLog log);

    /** Newest first. */
    List<ActivityLog> findByAccountId(int accountId);
}