package com.bryan.storage.mongodb;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.types.ObjectId;

import com.bryan.records.ActionType;
import com.bryan.records.ActivityLog;
import com.bryan.storage.LogData;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;

public class MongoLogData implements LogData {

    private final MongoCollection<Document> logs;

    public MongoLogData(MongoDatabase database) {
        this.logs = database.getCollection("activity_logs");
    }

    @Override
    public ActivityLog save(ActivityLog log) {
        Document doc = new Document("_id", new ObjectId())
                .append("employeeId", log.getEmployeeId())
                .append("actionType", log.getActionType().name())
                .append("accountId", log.getAccountId())
                .append("customerId", log.getCustomerId())
                .append("details", log.getDetails())
                .append("timestamp", Date.from(log.getTimestamp()));
        logs.insertOne(doc);
        return toLog(doc);
    }

    @Override
    public List<ActivityLog> findByAccountId(long accountId) {
        List<ActivityLog> result = new ArrayList<>();
        for (Document doc : logs.find(Filters.eq("accountId", accountId))
                .sort(Sorts.descending("timestamp"))) {
            result.add(toLog(doc));
        }
        return result;
    }

    private ActivityLog toLog(Document doc) {
        return new ActivityLog(
                doc.getObjectId("_id").toHexString(),
                doc.getLong("employeeId"),
                ActionType.valueOf(doc.getString("actionType")),
                doc.getLong("accountId"),
                doc.getLong("customerId"),
                doc.getString("details"),
                doc.getDate("timestamp").toInstant());
    }
}