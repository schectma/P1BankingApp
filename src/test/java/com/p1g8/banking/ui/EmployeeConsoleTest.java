package com.p1g8.banking.ui;

import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.exception.CustomerNotFoundException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.CustomerSummary;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.NoteFilter;
import com.p1g8.banking.service.AccountFreezeService;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.Log;
import com.p1g8.banking.model.LogFilter;
import com.p1g8.banking.service.AccountNoteService;
import com.p1g8.banking.service.ActivityLogQueryService;
import com.p1g8.banking.service.EmployeeAuthenticationService;
import com.p1g8.banking.service.EmployeeCustomerLookupService;
import com.p1g8.banking.service.WireTransferService;
import com.p1g8.banking.exception.PostTransactionException;
import com.p1g8.banking.exception.DataAccessException;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeConsoleTest {

    private final EmployeeAuthenticationService authenticationService = mock(EmployeeAuthenticationService.class);
    private final EmployeeCustomerLookupService lookupService = mock(EmployeeCustomerLookupService.class);
    private final WireTransferService wireTransferService = mock(WireTransferService.class);
    private final AccountFreezeService freezeService = mock(AccountFreezeService.class);
    private final AccountNoteService noteService = mock(AccountNoteService.class);
    private final ActivityLogQueryService logQueryService = mock(ActivityLogQueryService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final Employee employee = new Employee(3, "Jamie", "Lee", "jlee", "hash", Instant.now());

    private EmployeeConsole console(String input) {
        ConsoleIO io = new ConsoleIO(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out));
        return new EmployeeConsole(io, authenticationService, lookupService, wireTransferService, freezeService,
                noteService, logQueryService);
    }

    /** Logs in as the test employee, runs the given menu inputs, then logs out and backs out. */
    private void runLoggedIn(String... menuInputs) {
        when(authenticationService.authenticate("jlee", "secret")).thenReturn(employee);
        StringBuilder input = new StringBuilder("1\njlee\nsecret\n");
        for (String line : menuInputs) {
            input.append(line).append("\n");
        }
        input.append("15\n2\n");
        console(input.toString()).run();
    }

    @Test
    void loginWithBadCredentialsShowsMessageAndReturnsToMenu() {
        when(authenticationService.authenticate("jlee", "wrong"))
                .thenThrow(new AuthenticationException("Invalid username or password"));

        console(String.join("\n", "1", "jlee", "wrong", "2") + "\n").run();

        assertTrue(out.toString().contains("Invalid username or password"));
    }

    @Test
    void searchCustomersPrintsMatches() {
        when(lookupService.searchCustomers(employee, "Grace")).thenReturn(List.of(
                new CustomerSummary(5, "Grace", "Hopper")));

        runLoggedIn("1", "Grace");

        verify(lookupService).searchCustomers(employee, "Grace");
        assertTrue(out.toString().contains("Grace Hopper"));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void viewCustomerAccountsPrintsAccounts() {
        when(lookupService.getCustomerAccounts(employee, 5L)).thenReturn(List.of(
                new BankAccount(20, 5, "1112223334", AccountType.SAVINGS,
                        new BigDecimal("500.00"), AccountStatus.ACTIVE, Instant.now())));

        runLoggedIn("2", "5");

        verify(lookupService).getCustomerAccounts(employee, 5L);
        assertTrue(out.toString().contains("1112223334"));
    }

    @Test
    void viewCustomerTransactionHistoryUnknownCustomerShowsMessage() {
        when(lookupService.getCustomerTransactionHistory(any(), anyLong()))
                .thenThrow(new CustomerNotFoundException("Customer not found."));

        runLoggedIn("3", "999");

        assertTrue(out.toString().contains("Customer not found."));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void viewCustomerTransactionHistoryPrintsTransactions() {
        when(lookupService.getCustomerTransactionHistory(employee, 5L)).thenReturn(List.of(
                new Transaction(200, 20, null, TransactionType.WITHDRAWAL,
                        new BigDecimal("50.00"), new BigDecimal("450.00"), null, Instant.now())));

        runLoggedIn("3", "5");

        verify(lookupService).getCustomerTransactionHistory(employee, 5L);
        assertTrue(out.toString().contains("WITHDRAWAL"));
    }

    @Test
    void wireTransferPassesNoteAndPrintsConfirmation() {
        runLoggedIn("4", "20", "21", "100.00", "Customer requested by phone");

        verify(wireTransferService).wireTransfer(3L, 20L, 21L, new BigDecimal("100.00"),
                "Customer requested by phone");
        assertTrue(out.toString().contains("Wire transfer of $100.00 completed."));
    }

    @Test
    void wireTransferRepromptsForBlankNote() {
        runLoggedIn("4", "20", "21", "100.00", "", "Verified with customer");

        verify(wireTransferService).wireTransfer(3L, 20L, 21L, new BigDecimal("100.00"),
                "Verified with customer");
        assertTrue(out.toString().contains("cannot be blank"));
    }

    @Test
    void freezeAccountCallsFreezeService() {
        runLoggedIn("5", "20");

        verify(freezeService).freezeAccount(3L, 20L);
        assertTrue(out.toString().contains("Account frozen."));
    }

    @Test
    void freezeFailureShowsMessageAndStaysInMenu() {
        doThrow(new InvalidAccountStatusException("Only active accounts can be frozen"))
                .when(freezeService).freezeAccount(3L, 20L);

        runLoggedIn("5", "20");

        assertTrue(out.toString().contains("Only active accounts can be frozen"));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void unfreezeAccountPassesNote() {
        runLoggedIn("6", "20", "Fraud review cleared");

        verify(freezeService).unfreezeAccount(3L, 20L, "Fraud review cleared");
        assertTrue(out.toString().contains("Account unfrozen."));
    }

    @Test
    void addNoteShowsSuggestedTagsAndPassesTypedTags() {
        when(noteService.getSuggestedTags()).thenReturn(List.of("general", "wire-transfer"));
        when(noteService.getTagsInUse(3L)).thenReturn(List.of("fraud-review"));
        when(noteService.addNote(eq(3L), eq(20L), eq("Called customer"), anyList()))
                .thenReturn(new AccountNote(20, 3, "Called customer",
                        List.of("customer-contact", "follow-up"), null, Instant.now()));

        runLoggedIn("7", "20", "Customer Contact, follow up", "Called customer");

        verify(noteService).addNote(3L, 20L, "Called customer", List.of("Customer Contact", " follow up"));
        assertTrue(out.toString().contains("Suggested tags: [general, wire-transfer]"));
        assertTrue(out.toString().contains("Tags already in use: [fraud-review]"));
        assertTrue(out.toString().contains("Note saved with tags [customer-contact, follow-up]."));
    }

    @Test
    void addNoteWithBlankTagsPassesEmptyList() {
        when(noteService.addNote(eq(3L), eq(20L), eq("Checked in"), anyList()))
                .thenReturn(new AccountNote(20, 3, "Checked in", List.of("general"), null, Instant.now()));

        runLoggedIn("7", "20", "", "Checked in");

        verify(noteService).addNote(3L, 20L, "Checked in", List.of());
    }

    @Test
    void flagSuspiciousActivityWithOptionalTransaction() {
        runLoggedIn("8", "20", "", "Unusual login pattern");

        verify(noteService).flagSuspiciousActivity(3L, 20L, "Unusual login pattern", null);
        assertTrue(out.toString().contains("flagged for suspicious activity"));
    }

    @Test
    void flagSuspiciousActivityLinkedToTransaction() {
        runLoggedIn("8", "20", "200", "Large withdrawal");

        verify(noteService).flagSuspiciousActivity(3L, 20L, "Large withdrawal", 200L);
    }

    @Test
    void viewNotesPrintsTags() {
        when(noteService.getNotes(3L, 20L)).thenReturn(List.of(
                new AccountNote(20, 3, "Called customer", List.of("customer-contact"), null, Instant.now())));

        runLoggedIn("9", "20");

        assertTrue(out.toString().contains("[customer-contact]: Called customer"));
    }

    @Test
    void searchNotesByTagsAcrossAllAccounts() {
        when(noteService.searchByTags(3L, null, List.of("fraud", " wire-transfer"), true))
                .thenReturn(List.of());

        runLoggedIn("10", "", "fraud, wire-transfer", "y");

        verify(noteService).searchByTags(3L, null, List.of("fraud", " wire-transfer"), true);
        assertTrue(out.toString().contains("No matching notes."));
    }

    @Test
    void filterNotesByAuthorAndDateRange() {
        when(noteService.searchNotes(eq(3L), any(NoteFilter.class))).thenReturn(List.of());

        runLoggedIn("11", "", "4", "y", "2026-01-01", "2026-02-01");

        org.mockito.ArgumentCaptor<NoteFilter> captor = org.mockito.ArgumentCaptor.forClass(NoteFilter.class);
        verify(noteService).searchNotes(eq(3L), captor.capture());
        NoteFilter filter = captor.getValue();
        assertEquals(null, filter.getAccountId());
        assertEquals(4L, filter.getEmployeeId());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), filter.getFrom());
        assertEquals(Instant.parse("2026-02-01T00:00:00Z"), filter.getToExclusive());
    }

    @Test
    void viewOpenSuspiciousFlagsListsAccounts() {
        when(noteService.getAccountsWithOpenSuspiciousFlags(3L)).thenReturn(List.of(2L, 9L));

        runLoggedIn("12");

        assertTrue(out.toString().contains("Account 2"));
        assertTrue(out.toString().contains("Account 9"));
    }

    @Test
    void viewOpenSuspiciousFlagsWhenNoneShowsMessage() {
        when(noteService.getAccountsWithOpenSuspiciousFlags(3L)).thenReturn(List.of());

        runLoggedIn("12");

        assertTrue(out.toString().contains("No accounts have open suspicious-activity flags."));
    }

    @Test
    void viewAccountActivityLogPrintsEntries() {
        when(logQueryService.getAccountLog(3L, 20L)).thenReturn(List.of(
                new Log(3, 5, 20, ActionType.FREEZE, "Account frozen", Instant.now())));

        runLoggedIn("13", "20");

        verify(logQueryService).getAccountLog(3L, 20L);
        assertTrue(out.toString().contains("FREEZE account 20: Account frozen"));
    }

    @Test
    void filterActivityLogsBuildsFilterFromAnswers() {
        when(logQueryService.searchLogs(eq(3L), any(LogFilter.class))).thenReturn(List.of());

        runLoggedIn("14", "20", "4", "unfreeze", "y", "2026-01-01", "2026-02-01");

        org.mockito.ArgumentCaptor<LogFilter> captor = org.mockito.ArgumentCaptor.forClass(LogFilter.class);
        verify(logQueryService).searchLogs(eq(3L), captor.capture());
        LogFilter filter = captor.getValue();
        assertEquals(20L, filter.getAccountId());
        assertEquals(4L, filter.getEmployeeId());
        assertEquals(ActionType.UNFREEZE, filter.getActionType());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), filter.getFrom());
        assertEquals(Instant.parse("2026-02-01T00:00:00Z"), filter.getToExclusive());
        assertTrue(out.toString().contains("No matching activity."));
    }

    @Test
    void filterActivityLogsWithAllBlankMeansNoFilters() {
        when(logQueryService.searchLogs(eq(3L), any(LogFilter.class))).thenReturn(List.of());

        runLoggedIn("14", "", "", "", "n");

        org.mockito.ArgumentCaptor<LogFilter> captor = org.mockito.ArgumentCaptor.forClass(LogFilter.class);
        verify(logQueryService).searchLogs(eq(3L), captor.capture());
        LogFilter filter = captor.getValue();
        assertEquals(null, filter.getAccountId());
        assertEquals(null, filter.getEmployeeId());
        assertEquals(null, filter.getActionType());
        assertEquals(null, filter.getFrom());
    }
    // US-46: Report secondary failure without suggesting the transfer failed.
    @Test
    void wireTransferNoteFailureShowsCompletedActionWarning() {
        doThrow(new PostTransactionException(
                "Transfer completed but the note could not be saved",
                new RuntimeException("MongoDB unavailable")))
                .when(wireTransferService).wireTransfer(
                        3L, 20L, 21L, new BigDecimal("100.00"),
                        "Customer request");

        runLoggedIn("4", "20", "21", "100.00", "Customer request");

        String output = out.toString();

        assertTrue(output.contains(
                "Warning: Transfer completed but the note could not be saved"));
        assertTrue(output.contains(
                "Do not repeat the completed action."));
        assertFalse(output.contains(
                "Could not complete that action:"));
        assertTrue(output.contains("Logged out."));

        verify(wireTransferService).wireTransfer(
                3L, 20L, 21L, new BigDecimal("100.00"),
                "Customer request");
    }
    // US-46: Report log failure after a completed freeze.
    @Test
    void freezeLogFailureShowsCompletedActionWarning() {
        doThrow(new PostTransactionException(
                "Account frozen but the activity log could not be saved",
                new RuntimeException("MongoDB unavailable")))
                .when(freezeService).freezeAccount(3L, 20L);

        runLoggedIn("5", "20");

        String output = out.toString();

        assertTrue(output.contains(
                "Warning: Account frozen but the activity log could not be saved"));
        assertTrue(output.contains(
                "Do not repeat the completed action."));
        assertFalse(output.contains(
                "Could not complete that action:"));
        assertTrue(output.contains("Logged out."));

        verify(freezeService).freezeAccount(3L, 20L);
    }
    // US-46: Report all secondary failures after a completed action.
    @Test
    void unfreezeMultipleFailuresShowsAllWarnings() {
        PostTransactionException failure = new PostTransactionException(
                "Account unfrozen but the note could not be saved",
                new RuntimeException("Note unavailable"));

        failure.addSuppressed(new DataAccessException(
                "Action completed but the activity log could not be saved",
                null));

        doThrow(failure).when(freezeService).unfreezeAccount(
                3L, 20L, "Fraud review cleared");

        runLoggedIn("6", "20", "Fraud review cleared");

        String output = out.toString();

        assertTrue(output.contains(
                "Warning: Account unfrozen but the note could not be saved"));
        assertTrue(output.contains(
                "Additional warning: Action completed but the activity log could not be saved"));
        assertTrue(output.contains(
                "Do not repeat the completed action."));
        assertFalse(output.contains(
                "Could not complete that action:"));
        assertTrue(output.contains("Logged out."));

        verify(freezeService).unfreezeAccount(
                3L, 20L, "Fraud review cleared");
    }
    // US-46: Actual transaction failures must remain regular errors.
    @Test
    void wireTransferDatabaseFailureShowsRegularError() {
        doThrow(new DataAccessException(
                "Transfer could not be completed", null))
                .when(wireTransferService).wireTransfer(
                        3L, 20L, 21L, new BigDecimal("100.00"),
                        "Customer request");

        runLoggedIn("4", "20", "21", "100.00", "Customer request");

        String output = out.toString();

        assertTrue(output.contains(
                "Could not complete that action: Transfer could not be completed"));
        assertFalse(output.contains(
                "Do not repeat the completed action."));
        assertFalse(output.contains(
                "Wire transfer of $100.00 completed."));
        assertTrue(output.contains("Logged out."));
    }
}
