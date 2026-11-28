package com.p1g8.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.p1g8.banking.config.MongoConfig;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.NoteFilter;

import java.util.List;
import java.util.Properties;
import java.util.Optional;

public class MongoAccountNoteDaoTest {
    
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

        MongoConfig config = new MongoConfig(properties);

        return new MongoAccountNoteDao(config.getDatabase());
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

    @Test
    void findByIdReturnsMatchingNote() throws Exception {
        MongoAccountNoteDao dao = createDao();
        long id = System.currentTimeMillis();
        AccountNote note = new AccountNote(
            id, id, 1L, "findById test", List.of("lookup"), null, Instant.now());
        dao.create(note);

        Optional<AccountNote> found = dao.findById(id);

        assertTrue(found.isPresent());
        assertEquals(id, found.get().getId());
        assertTrue(dao.findById(Long.MIN_VALUE).isEmpty());
    }

    @Test
    void findDistinctTagsContainsStoredTag() throws Exception {
        MongoAccountNoteDao dao = createDao();
        long id = System.currentTimeMillis();
        String tag = "distinct-" + id;
        dao.create(new AccountNote(id, id, 1L, "distinct tag test",
            List.of(tag), null, Instant.now()));

        assertTrue(dao.findDistinctTags().contains(tag));
    }

    @Test
    void findAccountIdsWithOpenFlagExcludesResolvedFlags() throws Exception {
        MongoAccountNoteDao dao = createDao();
        long now = System.currentTimeMillis();
        long openAccountId = now;
        long resolvedAccountId = now + 1;
        dao.create(new AccountNote(now, openAccountId, 1L, "open flag",
            List.of("suspicious-activity"), null, Instant.now()));
        dao.create(new AccountNote(now + 1, resolvedAccountId, 1L, "flag raised",
            List.of("suspicious-activity"), null, Instant.now().minusSeconds(10)));
        dao.create(new AccountNote(now + 2, resolvedAccountId, 1L, "flag resolved",
            List.of("resolved"), null, Instant.now()));

        List<Long> flaggedAccountIds = dao.findAccountIdsWithOpenFlag();

        assertTrue(flaggedAccountIds.contains(openAccountId));
        assertFalse(flaggedAccountIds.contains(resolvedAccountId));
    }
}
