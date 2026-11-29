package com.p1g8.banking.dao.mongo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.p1g8.banking.dao.LogDao;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.Log;
import com.p1g8.banking.model.LogFilter;

public class MongoLogDao implements LogDao {

    private final MongoCollection<Document> collection;

    public MongoLogDao(MongoDatabase database) {
        this(database, "activity_logs");
    }

    public MongoLogDao(
        MongoDatabase database,
        String collectionName) {

        this.collection =
            database.getCollection(collectionName);
    }

    Document toDocument(Log log) {

        return new Document()
                .append("employeeId",
                        log.getEmployeeId())
                .append("customerId",
                        log.getCustomerId())
                .append("accountId",
                        log.getAccountId())
                .append("actionType",
                        log.getActionType().name())
                .append("details",
                        log.getDetails())
                .append("createdAt",
                        Date.from(
                                log.getCreatedAt()));
    }

    Log fromDocument(Document document) {

        Date createdAt =
                document.getDate(
                        "createdAt");

        return new Log(
                document.getLong("employeeId"),
                document.getLong("customerId"),
                document.getLong("accountId"),
                ActionType.valueOf(
                        document.getString(
                                "actionType")),
                document.getString(
                        "details"),
                createdAt.toInstant());
    }

    @Override
    public Log create(Log log) {
        collection.insertOne(toDocument(log));
        return log;
    }

    @Override
    public List<Log> findByAccountId(long accountId) {

        List<Log> logs = new ArrayList<>();

        FindIterable<Document> documents =
            collection.find(Filters.eq(
                "accountId",
                accountId));

        for (Document document : documents) {
            logs.add(fromDocument(document));
        }

        return logs;
    }

    @Override
    public List<Log> findByEmployeeId(long employeeId) {

        List<Log> logs = new ArrayList<>();

        FindIterable<Document> documents =
            collection.find(Filters.eq(
                "employeeId",
                employeeId));

        for (Document document : documents) {
            logs.add(fromDocument(document));
        }

        return logs;
    }


    @Override
    public List<Log> findByActionType(ActionType type) {

        List<Log> logs = new ArrayList<>();

        FindIterable<Document> documents =
            collection.find(Filters.eq(
                "actionType",
                type.name()));

        for (Document document : documents) {
            logs.add(fromDocument(document));
        }

        return logs;
    }

    @Override
    public List<Log> findByDateRange(
        Instant start,
        Instant end) {

        List<Log> logs = new ArrayList<>();

        FindIterable<Document> documents =
            collection.find(Filters.and(
                Filters.gte(
                    "createdAt",
                    Date.from(start)),
                Filters.lt(
                    "createdAt",
                    Date.from(end))));

        for (Document document : documents) {
            logs.add(fromDocument(document));
        }

        return logs;
    }

    @Override
    public List<Log> findByFilter(LogFilter filter) {
        List<Bson> criteria = new ArrayList<>();

        if (filter.getAccountId() != null) {
            criteria.add(Filters.eq("accountId", filter.getAccountId()));
        }
        if (filter.getEmployeeId() != null) {
            criteria.add(Filters.eq("employeeId", filter.getEmployeeId()));
        }
        if (filter.getActionType() != null) {
            criteria.add(Filters.eq("actionType", filter.getActionType().name()));
        }
        if (filter.getFrom() != null) {
            criteria.add(Filters.gte("createdAt", Date.from(filter.getFrom())));
        }
        if (filter.getToExclusive() != null) {
            criteria.add(Filters.lt("createdAt", Date.from(filter.getToExclusive())));
        }

        Bson query = criteria.isEmpty()
            ? new Document()
            : Filters.and(criteria);
        List<Log> logs = new ArrayList<>();
        for (Document document : collection.find(query)) {
            logs.add(fromDocument(document));
        }
        return logs;
    }
}