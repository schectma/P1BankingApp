package com.p1g8.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.p1g8.banking.config.MongoConfig;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.Log;

public class MongoLogDaoTest {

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

        MongoConfig config = new MongoConfig(properties);

        return new MongoLogDao(config.getDatabase());
    }

    @Test
    void createPersistsLog()
            throws Exception {

        MongoLogDao dao = createDao();

        long uniqueId =
                System.currentTimeMillis();

        Log log = new Log(
            uniqueId,
            10L,
            20L,
            30L,
            ActionType.NOTE,
            "DAO create test",
            Instant.now());

        Log persisted = dao.create(log);

        assertEquals(
            log.getId(),
            persisted.getId());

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

        long uniqueId = System.currentTimeMillis();

        long accountId = uniqueId;

        Log log = new Log(
            uniqueId,
            10L,
            20L,
            accountId,
            ActionType.NOTE,
            "findByAccountId test",
            Instant.now());

        dao.create(log);

        List<Log> logs = dao.findByAccountId(accountId);

        assertFalse(logs.isEmpty());

        boolean found = logs.stream().anyMatch(
            l -> l.getId() == uniqueId);

        assertTrue(found);
    }

    @Test
    void findByEmployeeIdReturnsMatchingLogs() throws Exception {

        MongoLogDao dao = createDao();

        long uniqueId = System.currentTimeMillis();
        long employeeId = System.currentTimeMillis();
        long accountId = uniqueId;

        Log log = new Log(
            uniqueId,
            employeeId,
            20L,
            accountId,
            ActionType.NOTE,
            "findByEmployeeId test",
            Instant.now());

        dao.create(log);

        List<Log> logs = dao.findByEmployeeId(employeeId);

        assertFalse(logs.isEmpty());

        boolean found = logs.stream().anyMatch(
            l -> l.getId() == uniqueId);

        assertTrue(found);
    }

    @Test
    void findByActionTypeReturnsMatchingLogs() throws Exception {

        MongoLogDao dao = createDao();

        long uniqueId = System.currentTimeMillis();

        Log log = new Log(
            uniqueId,
            10L,
            20L,
            30L,
            ActionType.NOTE,
            "findByActionType test",
            Instant.now());

        dao.create(log);

        List<Log> logs = dao.findByActionType(ActionType.NOTE);

        assertFalse(logs.isEmpty());

        boolean found = logs.stream()
            .anyMatch(l -> l.getId() == uniqueId);

        assertTrue(found);
    }

    @Test
    void findByDateRangeReturnsMatchingLogs() throws Exception {

        MongoLogDao dao = createDao();

        Instant now = Instant.now();

        long uniqueId = System.currentTimeMillis();

        Log log = new Log(
            uniqueId,
            10L,
            20L,
            30L,
            ActionType.NOTE,
            "findByDateRange test",
            now);

        dao.create(log);

        List<Log> logs = dao.findByDateRange(
            now.minusSeconds(60),
            now.plusSeconds(60));

        assertFalse(logs.isEmpty());

        boolean found =
            logs.stream()
                .anyMatch(l -> l.getId() == uniqueId);

        assertTrue(found);
    }
}
