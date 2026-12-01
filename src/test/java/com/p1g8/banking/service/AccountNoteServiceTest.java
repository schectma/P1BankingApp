package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.NoteFilter;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;

class AccountNoteServiceTest {

    private AccountDao accountDao;
    private AccountNoteDao noteDao;
    private EmployeeDao employeeDao;
    private TransactionDao transactionDao;
    private ActivityLogService activityLog;
    private AccountNoteService service;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        noteDao = mock(AccountNoteDao.class);
        employeeDao = mock(EmployeeDao.class);
        transactionDao = mock(TransactionDao.class);
        activityLog = mock(ActivityLogService.class);
        service = new AccountNoteService(accountDao, noteDao, employeeDao, transactionDao, activityLog);

        when(employeeDao.findById(5L)).thenReturn(Optional.of(new Employee(5L, "Ann", "Lee", "alee", "hash", Instant.now())));
        when(accountDao.findById(10L)).thenReturn(Optional.of(new BankAccount(10L, 1L, "1234567890", AccountType.CHECKING,
                BigDecimal.TEN, AccountStatus.ACTIVE, Instant.now())));
        when(noteDao.create(any(AccountNote.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void shouldLogNoteCreation() {
        service.addNote(5L, 10L, "Looks fine", "general");

        verify(activityLog).record(5L, 10L, ActionType.NOTE, "Note added with tags [general]");
    }

    @Test
    void shouldReportNoteSaveFailureAndSkipLog() {
        when(noteDao.create(any(AccountNote.class))).thenThrow(new RuntimeException("mongo down"));

        assertThrows(DataAccessException.class, () -> service.addNote(5L, 10L, "Looks fine"));
        verify(activityLog, never()).record(anyLong(), anyLong(), any(), any());
    }

    @Test
    void addNoteStoresTrimmedTextWithAuthorAndAccount() {
        AccountNote note = service.addNote(5L, 10L, "  Customer called  ");

        assertEquals("Customer called", note.getText());
        assertEquals(5L, note.getEmployeeId());
        assertEquals(10L, note.getAccountId());
    }

    @Test
    void addNoteWithoutTagDefaultsToGeneral() {
        assertEquals(List.of("general"), service.addNote(5L, 10L, "text").getTags());
    }

    @Test
    void addNoteStoresGivenTag() {
        assertEquals(List.of("wire-transfer"),
                service.addNote(5L, 10L, "text", "wire-transfer").getTags());
    }

    @Test
    void addNoteNormalizesTag() {
        assertEquals(List.of("customer-contact"),
                service.addNote(5L, 10L, "text", "  Customer_Contact ").getTags());
    }

    @Test
    void addNoteWithBlankTagDefaultsToGeneral() {
        assertEquals(List.of("general"), service.addNote(5L, 10L, "text", "  ").getTags());
    }

    @Test
    void addNoteStoresMultipleNormalizedTagsWithoutDuplicates() {
        AccountNote note = service.addNote(5L, 10L, "text",
                List.of("Wire Transfer", "customer-request", "wire-transfer", " "));

        assertEquals(List.of("wire-transfer", "customer-request"), note.getTags());
    }

    @Test
    void addNoteWithNoTagsDefaultsToGeneral() {
        assertEquals(List.of("general"), service.addNote(5L, 10L, "text", List.of()).getTags());
    }

    @Test
    void addNoteRejectsBlankText() {
        assertThrows(ValidationException.class, () -> service.addNote(5L, 10L, "  "));
        verify(noteDao, never()).create(any());
    }

    @Test
    void addNoteRejectsNonEmployee() {
        assertThrows(UnauthorizedAccessException.class, () -> service.addNote(6L, 10L, "text"));
        verify(noteDao, never()).create(any());
    }

    @Test
    void addNoteRejectsUnknownAccount() {
        assertThrows(AccountNotFoundException.class, () -> service.addNote(5L, 11L, "text"));
        verify(noteDao, never()).create(any());
    }

    private Transaction transaction(long id, long accountId) {
        return new Transaction(id, accountId, null, TransactionType.WITHDRAWAL, BigDecimal.ONE,
                BigDecimal.ONE, null, Instant.now());
    }

    @Test
    void flagSuspiciousActivityTagsNoteAndLinksTransaction() {
        when(transactionDao.findById(7L)).thenReturn(Optional.of(transaction(7L, 10L)));

        AccountNote note = service.flagSuspiciousActivity(5L, 10L, "odd withdrawal", 7L);

        assertEquals(List.of("suspicious-activity"), note.getTags());
        assertEquals(7L, note.getRelatedTransactionId());
    }

    @Test
    void flagSuspiciousActivityWorksWithoutTransaction() {
        AccountNote note = service.flagSuspiciousActivity(5L, 10L, "odd pattern", null);

        assertEquals(List.of("suspicious-activity"), note.getTags());
        assertNull(note.getRelatedTransactionId());
    }

    @Test
    void flagSuspiciousActivityRejectsTransactionOfAnotherAccount() {
        when(transactionDao.findById(7L)).thenReturn(Optional.of(transaction(7L, 99L)));

        assertThrows(ValidationException.class, () -> service.flagSuspiciousActivity(5L, 10L, "x", 7L));
        verify(noteDao, never()).create(any());
    }

    @Test
    void flagSuspiciousActivityRejectsUnknownTransaction() {
        when(transactionDao.findById(8L)).thenReturn(Optional.empty());

        assertThrows(ValidationException.class, () -> service.flagSuspiciousActivity(5L, 10L, "x", 8L));
    }

    @Test
    void getNotesReturnsNewestFirst() {
        AccountNote older = new AccountNote(10L, 5L, "old", List.of("general"), null, Instant.parse("2025-01-01T00:00:00Z"));
        AccountNote newer = new AccountNote(10L, 5L, "new", List.of("general"), null, Instant.parse("2025-02-01T00:00:00Z"));
        when(noteDao.findByAccountId(10L)).thenReturn(List.of(older, newer));

        assertEquals(List.of(newer, older), service.getNotes(5L, 10L));
    }

    @Test
    void getNotesRejectsNonEmployee() {
        assertThrows(UnauthorizedAccessException.class, () -> service.getNotes(6L, 10L));
        verify(noteDao, never()).findByAccountId(anyLong());
    }

    @Test
    void searchNotesPassesFilterToDaoAndReturnsNewestFirst() {
        AccountNote older = new AccountNote(10L, 5L, "old", List.of("fraud-review"), null, Instant.parse("2025-01-01T00:00:00Z"));
        AccountNote newer = new AccountNote(11L, 5L, "new", List.of("fraud-review"), null, Instant.parse("2025-02-01T00:00:00Z"));
        NoteFilter filter = new NoteFilter(null, 5L, List.of("fraud-review"), false, null, null);
        when(noteDao.findByFilter(filter)).thenReturn(List.of(older, newer));

        assertEquals(List.of(newer, older), service.searchNotes(5L, filter));
    }

    @Test
    void searchNotesRejectsNonEmployee() {
        NoteFilter filter = new NoteFilter(null, null, List.of(), false, null, null);

        assertThrows(UnauthorizedAccessException.class, () -> service.searchNotes(6L, filter));
        verify(noteDao, never()).findByFilter(any());
    }

    @Test
    void searchByTagsNormalizesTagsAndSearchesAllAccounts() {
        AccountNote note = new AccountNote(10L, 5L, "n", List.of("fraud-review"), null, Instant.now());
        when(noteDao.findByFilter(any(NoteFilter.class))).thenReturn(List.of(note));

        assertEquals(List.of(note), service.searchByTags(5L, null, List.of("Fraud Review"), false));

        org.mockito.ArgumentCaptor<NoteFilter> captor = org.mockito.ArgumentCaptor.forClass(NoteFilter.class);
        verify(noteDao).findByFilter(captor.capture());
        assertEquals(List.of("fraud-review"), captor.getValue().getTags());
        assertNull(captor.getValue().getAccountId());
    }

    @Test
    void searchByTagsRejectsEmptyTags() {
        assertThrows(ValidationException.class, () -> service.searchByTags(5L, 10L, List.of(" "), true));
    }

    @Test
    void suggestedTagsIncludeStandardCategories() {
        assertEquals(List.of("general", "wire-transfer", "suspicious-activity", "customer-contact"),
                service.getSuggestedTags());
    }

    @Test
    void tagsInUseAreDistinctAndSorted() {
        when(noteDao.findByFilter(any(NoteFilter.class))).thenReturn(List.of(
                new AccountNote(10L, 5L, "a", List.of("fraud-review", "general"), null, Instant.now()),
                new AccountNote(11L, 5L, "b", List.of("general"), null, Instant.now())));

        assertEquals(List.of("fraud-review", "general"), service.getTagsInUse(5L));
    }

    private AccountNote tagged(long accountId, String tag, String at) {
        return new AccountNote(accountId, 5L, "n", List.of(tag), null, Instant.parse(at));
    }

    @Test
    void openFlagsExcludeAccountsResolvedAfterLastFlag() {
        when(noteDao.findByFilter(any(NoteFilter.class))).thenReturn(List.of(
                tagged(1L, "suspicious-activity", "2025-01-01T00:00:00Z"),
                tagged(1L, "resolved", "2025-01-02T00:00:00Z"),
                tagged(2L, "suspicious-activity", "2025-01-01T00:00:00Z"),
                tagged(3L, "suspicious-activity", "2025-01-01T00:00:00Z"),
                tagged(3L, "resolved", "2025-01-02T00:00:00Z"),
                tagged(3L, "suspicious-activity", "2025-01-03T00:00:00Z")));

        assertEquals(List.of(2L, 3L), service.getAccountsWithOpenSuspiciousFlags(5L));
    }

    @Test
    void openFlagsRejectNonEmployee() {
        assertThrows(UnauthorizedAccessException.class, () -> service.getAccountsWithOpenSuspiciousFlags(6L));
    }

    //US-38: notes are append-only; corrections are new notes
    @Test
    void noteStoreAndServiceOfferNoEditOrDelete() {
        for (Class<?> type : List.of(AccountNoteDao.class, AccountNoteService.class)) {
            for (java.lang.reflect.Method method : type.getDeclaredMethods()) {
                String name = method.getName().toLowerCase();
                assertFalse(name.startsWith("update") || name.startsWith("delete")
                        || name.startsWith("edit") || name.startsWith("remove"),
                        type.getSimpleName() + " must not expose " + method.getName());
            }
        }
    }

    @Test
    void correctionIsStoredAsNewNote() {
        service.addNote(5L, 10L, "wrong amount noted");
        service.addNote(5L, 10L, "Correction: amount was 50");

        verify(noteDao, org.mockito.Mockito.times(2)).create(any(AccountNote.class));
    }

    //US-39: customers (non-employee IDs) can never read notes
    @Test
    void everyNoteReadRejectsNonEmployees() {
        long customerId = 6L;
        NoteFilter filter = new NoteFilter(null, null, List.of(), false, null, null);

        assertThrows(UnauthorizedAccessException.class, () -> service.getNotes(customerId, 10L));
        assertThrows(UnauthorizedAccessException.class, () -> service.searchNotes(customerId, filter));
        assertThrows(UnauthorizedAccessException.class,
                () -> service.searchByTags(customerId, null, List.of("general"), false));
        assertThrows(UnauthorizedAccessException.class, () -> service.getTagsInUse(customerId));
        assertThrows(UnauthorizedAccessException.class,
                () -> service.getAccountsWithOpenSuspiciousFlags(customerId));
        verify(noteDao, never()).findByAccountId(anyLong());
        verify(noteDao, never()).findByFilter(any());
    }
}
