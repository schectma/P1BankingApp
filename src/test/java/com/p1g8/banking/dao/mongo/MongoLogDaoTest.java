package com.p1g8.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.Log;
import com.p1g8.banking.model.LogFilter;

public class MongoLogDaoTest {

    private MongoClient mongoClient;
    private MongoDatabase database;
    private String collectionName;

    @AfterEach
    void cleanUp() {
        try {
            if (database != null && collectionName != null) {
                database.getCollection(collectionName).drop();
            }
        } finally {
            if (mongoClient != null) {
                mongoClient.close();
            }
        }
    }

    private MongoLogDao createDao() throws Exception {

        Properties properties = new Properties();

        try (InputStream in =
            getClass()
                .getClassLoader()
                .getResourceAsStream(
                        "application.properties")) {

            assertNotNull(in);

            properties.load(in);
        }

        mongoClient = MongoClients.create(
            properties.getProperty("mongo.connection.uri"));
        database = mongoClient.getDatabase(
            properties.getProperty("mongo.database.name"));
        collectionName = "activity_logs_test_"
            + UUID.randomUUID().toString().replace("-", "");

        return new MongoLogDao(database, collectionName);
    }

    @Test
    void createPersistsLog()
            throws Exception {

        MongoLogDao dao = createDao();

        String uniqueText =
            "create() test " + System.currentTimeMillis();

        Log log = new Log(
            10L,
            20L,
            30L,
            ActionType.NOTE,
            uniqueText,
            Instant.now());

        Log persisted = dao.create(log);

        assertEquals(uniqueText, persisted.getDetails());

        assertEquals(
            log.getEmployeeId(),
            persisted.getEmployeeId());

        assertEquals(
            log.getActionType(),
            persisted.getActionType());
    }

    @Test
    void findByAccountIdReturnsMatchingLogs() throws Exception {

        MongoLogDao dao = createDao();

        long accountId = System.currentTimeMillis();
        String uniqueText =
            "findByAccountId() test " + System.currentTimeMillis();

        Log log = new Log(
            10L,
            20L,
            accountId,
            ActionType.NOTE,
            uniqueText,
            Instant.now());

        dao.create(log);

        List<Log> logs = dao.findByAccountId(accountId);

        assertFalse(logs.isEmpty());

        boolean found = logs.stream().anyMatch(
            l -> l.getDetails().equals(uniqueText));

        assertTrue(found);
    }

    @Test
    void findByEmployeeIdReturnsMatchingLogs() throws Exception {

        MongoLogDao dao = createDao();

        long employeeId = System.currentTimeMillis();
        long accountId = System.currentTimeMillis();
        String uniqueText =
            "findByEmployeeId() test " + System.currentTimeMillis();

        Log log = new Log(
            employeeId,
            20L,
            accountId,
            ActionType.NOTE,
            uniqueText,
            Instant.now());

        dao.create(log);

        List<Log> logs = dao.findByEmployeeId(employeeId);

        assertFalse(logs.isEmpty());

        boolean found = logs.stream().anyMatch(
            l -> l.getDetails().equals(uniqueText));

        assertTrue(found);
    }

    @Test
    void findByActionTypeReturnsMatchingLogs() throws Exception {

        MongoLogDao dao = createDao();

        String uniqueText =
            "findByActionType() test " + System.currentTimeMillis();

        Log log = new Log(
            10L,
            20L,
            30L,
            ActionType.NOTE,
            uniqueText,
            Instant.now());

        dao.create(log);

        List<Log> logs = dao.findByActionType(ActionType.NOTE);

        assertFalse(logs.isEmpty());

        boolean found = logs.stream()
            .anyMatch(l -> l.getDetails().equals(uniqueText));

        assertTrue(found);
    }

    @Test
    void findByDateRangeReturnsMatchingLogs() throws Exception {

        MongoLogDao dao = createDao();

        Instant now = Instant.now();

        String uniqueText =
            "findByDateRange() test " + System.currentTimeMillis();

        Log log = new Log(
            10L,
            20L,
            30L,
            ActionType.NOTE,
            uniqueText,
            now);

        dao.create(log);

        List<Log> logs = dao.findByDateRange(
            now.minusSeconds(60),
            now.plusSeconds(60));

        assertFalse(logs.isEmpty());

        boolean found =
            logs.stream()
                .anyMatch(l -> l.getDetails().equals(uniqueText));

        assertTrue(found);
    }

    @Test
    void findByFilterCombinesEmployeeActionAndDateRange() throws Exception {
        MongoLogDao dao = createDao();
        String uniqueText =
            "combined filter test " + System.currentTimeMillis();
        long employeeId = System.currentTimeMillis();
        Instant createdAt = Instant.now();
        dao.create(new Log(
            employeeId, 20L, 30L, ActionType.TRANSFER,
            uniqueText, createdAt));

        LogFilter filter = new LogFilter(
            null,
            employeeId,
            ActionType.TRANSFER,
            createdAt.minusSeconds(1),
            createdAt.plusSeconds(1));

        List<Log> logs = dao.findByFilter(filter);

        assertTrue(logs.stream()
            .anyMatch(log -> log.getDetails().equals(uniqueText)));
    }
}
