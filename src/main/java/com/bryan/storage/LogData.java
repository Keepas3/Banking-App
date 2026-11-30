package com.bryan.storage;

import java.util.List;

import com.bryan.records.ActivityLog;

/** DAO interface for activity logs. */
public interface LogData {

    ActivityLog save(ActivityLog log);

    /** Newest first. */
    List<ActivityLog> findByAccountId(long accountId);
}