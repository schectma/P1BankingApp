package com.p1g8.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.NoteFilter;

class MongoAccountNoteDaoTest {

    private static final String COLLECTION_NAME = "account_notes_test";
    private MongoCollection<Document> collection;
    private MongoAccountNoteDao dao;

    @BeforeEach
    void setUp() {
        MongoDatabase database = mock(MongoDatabase.class);
        collection = mock(MongoCollection.class);
        when(database.getCollection(COLLECTION_NAME)).thenReturn(collection);
        dao = new MongoAccountNoteDao(database, COLLECTION_NAME);
    }

    @Test
    void createPersistsNote() {
        Instant createdAt = Instant.parse("2025-01-02T03:04:05Z");
        AccountNote note = new AccountNote(
            10L, 20L, "test note", List.of("TEST"), 30L, createdAt);

        assertSame(note, dao.create(note));

        org.mockito.ArgumentCaptor<Document> documentCaptor =
            org.mockito.ArgumentCaptor.forClass(Document.class);
        verify(collection).insertOne(documentCaptor.capture());
        Document persisted = documentCaptor.getValue();
        assertEquals(10L, persisted.getLong("accountId"));
        assertEquals(20L, persisted.getLong("employeeId"));
        assertEquals("test note", persisted.getString("text"));
        assertEquals(List.of("TEST"), persisted.getList("tags", String.class));
        assertEquals(30L, persisted.getLong("relatedTransactionId"));
        assertEquals(Date.from(createdAt), persisted.getDate("createdAt"));
    }

    @Test
    void findByAccountIdReturnsMatchingNotes() {
        returnDocument(noteDocument(
            42L, 10L, "account match", List.of("TEST"), null));

        List<AccountNote> notes = dao.findByAccountId(42L);

        assertEquals(1, notes.size());
        assertEquals(42L, notes.get(0).getAccountId());
        assertEquals("account match", notes.get(0).getText());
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
    void findByFilterReturnsNotesForAccount() {
        returnDocument(noteDocument(
            12345L, 1L, "account filter match", List.of("TEST"), null));
        NoteFilter filter = new NoteFilter(
            12345L, null, List.of(), false, null, null);

        List<AccountNote> results = dao.findByFilter(filter);

        assertTrue(results.stream()
            .anyMatch(note -> "account filter match".equals(note.getText())));
    }

    @Test
    void findByFilterReturnsMatchingTag() {
        returnDocument(noteDocument(
            12345L, 1L, "tag filter match", List.of("WIRE_TRANSFER"), null));
        NoteFilter filter = new NoteFilter(
            null, null, List.of("WIRE_TRANSFER"), false, null, null);

        List<AccountNote> results = dao.findByFilter(filter);

        assertTrue(results.stream()
            .anyMatch(note -> "tag filter match".equals(note.getText())));
        org.mockito.ArgumentCaptor<Bson> filterCaptor =
            org.mockito.ArgumentCaptor.forClass(Bson.class);
        verify(collection).find(filterCaptor.capture());
        assertEquals(
            BsonDocument.parse(
                "{\"$and\": [{\"tags\": {\"$in\": [\"WIRE_TRANSFER\"]}}]}").toJson(),
            filterCaptor.getValue().toBsonDocument(
                Document.class,
                MongoClientSettings.getDefaultCodecRegistry()).toJson());
    }

    private void returnDocument(Document document) {
        FindIterable<Document> results = mock(FindIterable.class);
        MongoCursor<Document> cursor = mock(MongoCursor.class);
        when(collection.find(any(Bson.class))).thenReturn(results);
        when(results.iterator()).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(true, false);
        when(cursor.next()).thenReturn(document);
    }

    private Document noteDocument(
        long accountId,
        long employeeId,
        String text,
        List<String> tags,
        Long relatedTransactionId) {
        return new Document()
            .append("accountId", accountId)
            .append("employeeId", employeeId)
            .append("text", text)
            .append("tags", tags)
            .append("relatedTransactionId", relatedTransactionId)
            .append("createdAt", Date.from(Instant.parse("2025-01-02T03:04:05Z")));
    }
}
