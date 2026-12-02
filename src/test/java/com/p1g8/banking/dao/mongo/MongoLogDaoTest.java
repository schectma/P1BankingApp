package com.p1g8.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import org.bson.BsonDocument;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.Log;
import com.p1g8.banking.model.LogFilter;

class MongoLogDaoTest {

    private static final String COLLECTION_NAME = "activity_logs_test";
    private MongoCollection<Document> collection;
    private MongoLogDao dao;

    @BeforeEach
    void setUp() {
        MongoDatabase database = mock(MongoDatabase.class);
        collection = mock(MongoCollection.class);
        when(database.getCollection(COLLECTION_NAME)).thenReturn(collection);
        dao = new MongoLogDao(database, COLLECTION_NAME);
    }

    @Test
    void createPersistsLog() {
        Instant createdAt = Instant.parse("2025-01-02T03:04:05Z");
        Log log = new Log(
            10L, 20L, 30L, ActionType.NOTE, "test log", createdAt);

        assertSame(log, dao.create(log));

        org.mockito.ArgumentCaptor<Document> documentCaptor =
            org.mockito.ArgumentCaptor.forClass(Document.class);
        verify(collection).insertOne(documentCaptor.capture());
        Document persisted = documentCaptor.getValue();
        assertEquals(10L, persisted.getLong("employeeId"));
        assertEquals(20L, persisted.getLong("customerId"));
        assertEquals(30L, persisted.getLong("accountId"));
        assertEquals(ActionType.NOTE.name(), persisted.getString("actionType"));
        assertEquals("test log", persisted.getString("details"));
        assertEquals(Date.from(createdAt), persisted.getDate("createdAt"));
    }

    @Test
    void findByAccountIdReturnsMatchingLogs() {
        Document document = logDocument(10L, 20L, 42L, "account match");
        returnDocument(document);

        List<Log> logs = dao.findByAccountId(42L);

        assertEquals(1, logs.size());
        assertEquals("account match", logs.get(0).getDetails());
        assertEquals(42L, logs.get(0).getAccountId());
        org.mockito.ArgumentCaptor<Bson> filterCaptor =
            org.mockito.ArgumentCaptor.forClass(Bson.class);
        verify(collection).find(filterCaptor.capture());
        assertEquals(
            BsonDocument.parse("{\"accountId\": 42}").toJson(),
            filterCaptor.getValue().toBsonDocument(
                Document.class,
                MongoClientSettings.getDefaultCodecRegistry()).toJson());
    }

    @Test
    void findByEmployeeIdReturnsMatchingLogs() {
        returnDocument(logDocument(52L, 20L, 30L, "employee match"));

        List<Log> logs = dao.findByEmployeeId(52L);

        assertEquals(1, logs.size());
        assertEquals("employee match", logs.get(0).getDetails());
        assertEquals(52L, logs.get(0).getEmployeeId());
        org.mockito.ArgumentCaptor<Bson> filterCaptor =
            org.mockito.ArgumentCaptor.forClass(Bson.class);
        verify(collection).find(filterCaptor.capture());
        assertEquals(
            BsonDocument.parse("{\"employeeId\": 52}").toJson(),
            filterCaptor.getValue().toBsonDocument(
                Document.class,
                MongoClientSettings.getDefaultCodecRegistry()).toJson());
    }

    @Test
    void findByActionTypeReturnsMatchingLogs() {
        returnDocument(logDocument(10L, 20L, 30L, "action match"));

        List<Log> logs = dao.findByActionType(ActionType.NOTE);

        assertEquals(1, logs.size());
        assertEquals("action match", logs.get(0).getDetails());
        assertEquals(ActionType.NOTE, logs.get(0).getActionType());
    }

    @Test
    void findByDateRangeReturnsMatchingLogs() {
        Instant createdAt = Instant.parse("2025-01-02T03:04:05Z");
        returnDocument(logDocument(
            10L, 20L, 30L, "date match", createdAt));

        List<Log> logs = dao.findByDateRange(
            createdAt.minusSeconds(60),
            createdAt.plusSeconds(60));

        assertEquals(1, logs.size());
        assertEquals("date match", logs.get(0).getDetails());
        assertEquals(createdAt, logs.get(0).getCreatedAt());
    }

    @Test
    void findByFilterReturnsMatchingLogs() {
        Instant createdAt = Instant.parse("2025-01-02T03:04:05Z");
        Document document = logDocument(
            52L, 20L, 30L, "filtered match", createdAt);
        document.put("actionType", ActionType.TRANSFER.name());
        returnDocument(document);
        LogFilter filter = new LogFilter(
            null,
            52L,
            ActionType.TRANSFER,
            createdAt.minusSeconds(1),
            createdAt.plusSeconds(1));

        List<Log> logs = dao.findByFilter(filter);

        assertTrue(logs.stream()
            .anyMatch(log -> "filtered match".equals(log.getDetails())));
    }

    @Test
    void createWrapsMongoExceptionAsDataAccessException() {
        Log log = new Log(
            10L, 20L, 30L, ActionType.NOTE, "test log", Instant.now());
        MongoException mongoException = new MongoException("write failed");
        doThrow(mongoException).when(collection).insertOne(any(Document.class));

        DataAccessException thrown = assertThrows(
            DataAccessException.class, () -> dao.create(log));

        assertSame(mongoException, thrown.getCause());
    }

    @Test
    void findByAccountIdWrapsMongoExceptionAsDataAccessException() {
        MongoException mongoException = new MongoException("read failed");
        when(collection.find(any(Bson.class))).thenThrow(mongoException);

        DataAccessException thrown = assertThrows(
            DataAccessException.class, () -> dao.findByAccountId(42L));

        assertSame(mongoException, thrown.getCause());
    }

    private void returnDocument(Document document) {
        FindIterable<Document> results = mock(FindIterable.class);
        MongoCursor<Document> cursor = mock(MongoCursor.class);
        when(collection.find(any(Bson.class))).thenReturn(results);
        when(results.iterator()).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(true, false);
        when(cursor.next()).thenReturn(document);
    }

    private Document logDocument(
        long employeeId,
        long customerId,
        long accountId,
        String details) {
        return logDocument(
            employeeId, customerId, accountId, details, Instant.now());
    }

    private Document logDocument(
        long employeeId,
        long customerId,
        long accountId,
        String details,
        Instant createdAt) {
        return new Document()
            .append("employeeId", employeeId)
            .append("customerId", customerId)
            .append("accountId", accountId)
            .append("actionType", ActionType.NOTE.name())
            .append("details", details)
            .append("createdAt", Date.from(createdAt));
    }
}
