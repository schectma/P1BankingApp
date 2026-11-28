package com.p1g8.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStream;
import java.time.Instant;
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
}
