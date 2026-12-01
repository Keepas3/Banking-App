package com.bryan.banking.dao.mongo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import com.bryan.banking.dao.interfaces.NoteDAO;
import com.bryan.banking.model.AccountNote;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;

public class NoteDAOImpl implements NoteDAO {

    private final MongoCollection<Document> notes;

    public NoteDAOImpl(MongoDatabase database) {
        this.notes = database.getCollection("account_notes");
                notes.createIndex(Indexes.ascending("tags"));
        notes.createIndex(Indexes.compoundIndex(
                Indexes.ascending("accountId"), Indexes.descending("createdAt")));
    }

    @Override
    public AccountNote save(AccountNote note) {
        Document doc = new Document("_id", new ObjectId())
                .append("accountId", note.getAccountId())
                .append("employeeId", note.getEmployeeId())
                .append("text", note.getText())
                .append("tags", note.getTags())
                .append("relatedTransactionId", note.getRelatedTransactionId())
                .append("createdAt", Date.from(note.getCreatedAt()));
        notes.insertOne(doc);
        return toNote(doc);
    }

    @Override
    public List<AccountNote> findByAccountId(int accountId) {
        List<AccountNote> result = new ArrayList<>();
        for (Document doc : notes.find(Filters.eq("accountId", accountId))
                .sort(Sorts.descending("createdAt"))) {
            result.add(toNote(doc));
        }
        return result;
    }

        @Override
    public List<AccountNote> findByTags(List<String> tags, boolean matchAll, Integer accountId) {
        Bson filter = matchAll ? Filters.all("tags", tags) : Filters.in("tags", tags);
        if (accountId != null) {
            filter = Filters.and(filter, Filters.eq("accountId", accountId));
        }
        List<AccountNote> result = new ArrayList<>();
        for (Document doc : notes.find(filter).sort(Sorts.descending("createdAt"))) {
            result.add(toNote(doc));
        }
        return result;
    }

    @Override
    public List<String> findAllTags() {
        return notes.distinct("tags", String.class).into(new ArrayList<>());
    }

    @Override
    public List<AccountNote> findByEmployeeId(int empid) {
        List <AccountNote> result = new ArrayList<>();
        for (Document doc : notes.find(Filters.eq("employeeId", empid)).sort(Sorts.descending("createdAt"))) {
            result.add(toNote(doc));
        }
        return result;
    }
    @Override
    public List<AccountNote> findByDateRange(Instant start, Instant end) {
        Bson filter = Filters.and(
                Filters.gte("createdAt", Date.from(start)),
                Filters.lt("createdAt", Date.from(end)));
        List<AccountNote> result = new ArrayList<>();
        for (Document doc : notes.find(filter).sort(Sorts.descending("createdAt"))) {
            result.add(toNote(doc));
        }
        return result;
    }

    private AccountNote toNote(Document doc) {
        return new AccountNote(
                doc.getInteger("accountId"),
                doc.getDate("createdAt").toInstant(),
                doc.getInteger("employeeId"),
                doc.getObjectId("_id").toHexString(),
                doc.getInteger("relatedTransactionId"),
                doc.getList("tags", String.class),
                doc.getString("text"));
    }
}