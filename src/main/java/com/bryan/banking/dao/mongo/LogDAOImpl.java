package com.bryan.banking.dao.mongo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import com.bryan.banking.dao.interfaces.LogDAO;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
public class LogDAOImpl implements LogDAO {

    private final MongoCollection<Document> logs;

        public LogDAOImpl(MongoDatabase database) {
        this.logs = database.getCollection("activity_logs");
        logs.createIndex(Indexes.compoundIndex(
                Indexes.ascending("accountId"), Indexes.descending("timestamp")));
        logs.createIndex(Indexes.compoundIndex(
                Indexes.ascending("employeeId"), Indexes.descending("timestamp")));
        logs.createIndex(Indexes.compoundIndex(
                Indexes.ascending("actionType"), Indexes.descending("timestamp")));
        logs.createIndex(Indexes.descending("timestamp"));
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
    public List<ActivityLog> findByAccountId(int accountId) {
        List<ActivityLog> result = new ArrayList<>();
        for (Document doc : logs.find(Filters.eq("accountId", accountId))
                .sort(Sorts.descending("timestamp"))) {
            result.add(toLog(doc));
        }
        return result;
    }

    @Override
    public List<ActivityLog> findByEmployeeId(int employeeId) {
        return find(Filters.eq("employeeId", employeeId));
    }

    @Override
    public List<ActivityLog> findByActionType(ActionType actionType) {
        return find(Filters.eq("actionType", actionType.name()));
    }

    @Override
    public List<ActivityLog> findByDateRange(Instant start, Instant end) {
        return find(Filters.and(
                Filters.gte("timestamp", Date.from(start)),
                Filters.lt("timestamp", Date.from(end))));
    }

    private List<ActivityLog> find(Bson filter) {
        List<ActivityLog> result = new ArrayList<>();
        for (Document doc : logs.find(filter).sort(Sorts.descending("timestamp"))) {
            result.add(toLog(doc));
        }
        return result;
    }

    private ActivityLog toLog(Document doc) {
        return new ActivityLog(
                doc.getObjectId("_id").toHexString(),
                doc.getInteger("employeeId"),
                ActionType.valueOf(doc.getString("actionType")),
                doc.getInteger("accountId"),
                doc.getInteger("customerId"),
                doc.getString("details"),
                doc.getDate("timestamp").toInstant());
    }
}