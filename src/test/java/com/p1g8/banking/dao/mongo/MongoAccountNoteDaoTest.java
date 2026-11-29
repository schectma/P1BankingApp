package com.p1g8.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.NoteFilter;

public class MongoAccountNoteDaoTest {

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

    private MongoAccountNoteDao createDao() throws Exception {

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
        collectionName = "account_notes_test_"
            + UUID.randomUUID().toString().replace("-", "");

        return new MongoAccountNoteDao(database, collectionName);
    }


    @Test
    void createPersistsNote() throws Exception {

        MongoAccountNoteDao dao = createDao();

        String uniqueText = "create test " + System.currentTimeMillis();
        AccountNote note =
                new AccountNote(
                        10L,
                        20L,
                        uniqueText,
                        List.of("TEST"),
                        null,
                        Instant.now());

        AccountNote persisted =
                dao.create(note);

        assertEquals(uniqueText, persisted.getText());
    }

    @Test
    void findByAccountIdReturnsMatchingNotes() throws Exception {

        MongoAccountNoteDao dao = createDao();

        long accountId = System.currentTimeMillis();

        AccountNote note =
            new AccountNote(
                accountId,
                10L,
                "findByAccountId test",
                List.of("TEST"),
                null,
                Instant.now());

        dao.create(note);

        List<AccountNote> notes =
            dao.findByAccountId(accountId);

        assertFalse(notes.isEmpty());

        boolean found =
            notes.stream()
                .anyMatch(n ->
                    n.getAccountId() == accountId);

        assertTrue(found);
    }

    @Test
    void findByFilterReturnsNotesForAccount() throws Exception {

        MongoAccountNoteDao dao = createDao();

        String uniqueText =
            "findByFilter() note test " + System.currentTimeMillis();

        AccountNote note = new AccountNote(
            12345L,
            1L,
            uniqueText,
            List.of("TEST"),
            null,
            Instant.now());

        dao.create(note);

        NoteFilter filter = new NoteFilter(
            12345L,
            null,
            List.of(),
            false,
            null,
            null);

        List<AccountNote> results = dao.findByFilter(filter);

        assertTrue(results.stream()
            .anyMatch(
                n -> uniqueText.equals(
                    n.getText()
                )
            )
        );
    }

    @Test
    void findByFilterReturnsMatchingTag()
            throws Exception {

        MongoAccountNoteDao dao =
                createDao();

        String uniqueText =
            "findByFilter() tag test " + System.currentTimeMillis();

        AccountNote note =
                new AccountNote(
                        12345L,
                        1L,
                        uniqueText,
                        List.of("WIRE_TRANSFER"),
                        null,
                        Instant.now());

        dao.create(note);

        NoteFilter filter =
                new NoteFilter(
                        null,
                        null,
                        List.of("WIRE_TRANSFER"),
                        false,
                        null,
                        null);

        List<AccountNote> results =
                dao.findByFilter(filter);

        assertTrue(results.stream()
            .anyMatch(
                n -> uniqueText.equals(
                    n.getText()
                )
            )
        );
    }
}
