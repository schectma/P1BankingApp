package com.p1g8.banking.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

class AccountNoteTest {

    @Test
    void toStringShowsTagsWithText() {
        AccountNote note = new AccountNote(1L, 2L, "called customer",
                List.of("wire-transfer", "customer-request"), null, Instant.parse("2025-01-01T00:00:00Z"));

        String shown = note.toString();

        assertTrue(shown.contains("wire-transfer"));
        assertTrue(shown.contains("customer-request"));
        assertTrue(shown.contains("called customer"));
    }
}
