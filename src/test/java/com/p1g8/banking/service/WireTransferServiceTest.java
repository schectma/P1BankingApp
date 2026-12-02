package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.*;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.BankAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoMoreInteractions;

// US-22: Employee wire transfer, US-23: required note
class WireTransferServiceTest {

    private AccountDao accountDao;
    private TransferDao transferDao;
    private AccountNoteDao noteDao;
    private ActivityLogService activityLog;
    private WireTransferService service;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        transferDao = mock(TransferDao.class);
        noteDao = mock(AccountNoteDao.class);
        activityLog = mock(ActivityLogService.class);
        service = new WireTransferService(accountDao, transferDao, noteDao, activityLog);
        givenAccount(1L, "500.00", AccountStatus.ACTIVE);
        givenAccount(2L, "50.00", AccountStatus.ACTIVE);
    }

    private void givenAccount(long id, String balance, AccountStatus status) {
        when(accountDao.findById(id)).thenReturn(Optional.of(new BankAccount(
                id, 10L + id, "000000000" + id, AccountType.CHECKING,
                new BigDecimal(balance), status, Instant.now())));
    }

    @Test
    void shouldLogWireTransferOnBothAccounts() {
        service.wireTransfer(99L, 1L, 2L, new BigDecimal("100.00"), "Customer request");

        verify(activityLog).record(99L, 1L, ActionType.TRANSFER, "Wire transfer of 100.00 to account 2");
        verify(activityLog).record(99L, 2L, ActionType.TRANSFER, "Wire transfer of 100.00 from account 1");
    }

    @Test
    void shouldReportLogFailureAfterCompletedTransfer() {
        org.mockito.Mockito.doThrow(new DataAccessException("log down", null))
                .when(activityLog).record(anyLong(), anyLong(), any(), any());

        assertThrows(DataAccessException.class,
                () -> service.wireTransfer(99L, 1L, 2L, new BigDecimal("100.00"), "Customer request"));

        verify(transferDao).transfer(1L, 2L, new BigDecimal("100.00"));
    }

    @Test
    void shouldTransferBetweenAnyCustomersAccounts() {
        service.wireTransfer(99L, 1L, 2L, new BigDecimal("100.00"), "Customer request");

        verify(transferDao).transfer(1L, 2L, new BigDecimal("100.00"));
    }

    @Test
    void shouldRejectInvalidAmount() {
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, null, "Customer request"));
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.ZERO, "Customer request"));
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, new BigDecimal("1.001"), "Customer request"));
        verify(transferDao, never()).transfer(anyLong(), anyLong(), any());
    }

    @Test
    void shouldRejectSameAccount() {
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 1L, BigDecimal.TEN, "Customer request"));
    }

    @Test
    void shouldRejectInsufficientFunds() {
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 2L, 1L, new BigDecimal("50.01"), "Customer request"));
        verify(transferDao, never()).transfer(anyLong(), anyLong(), any());
    }

    @Test
    void shouldRejectNonActiveAccount() {
        givenAccount(2L, "50.00", AccountStatus.FROZEN);

        assertThrows(InvalidAccountStatusException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN, "Customer request"));
        assertThrows(InvalidAccountStatusException.class, () -> service.wireTransfer(99L, 2L, 1L, BigDecimal.TEN, "Customer request"));
        verify(transferDao, never()).transfer(anyLong(), anyLong(), any());
    }

    @Test
    void shouldRejectMissingAccount() {
        when(accountDao.findById(2L)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN, "Customer request"));
    }

    @Test
    void shouldSaveNoteWithWireTransferTag() {
        service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN, " Customer request ");

        ArgumentCaptor<AccountNote> captor = ArgumentCaptor.forClass(AccountNote.class);
        verify(noteDao).create(captor.capture());
        assertEquals("Customer request", captor.getValue().getText());
        assertEquals(99L, captor.getValue().getEmployeeId());
        assertEquals(List.of("wire-transfer"), captor.getValue().getTags());
    }

    @Test
    void shouldRejectMissingNoteBeforeTransferring() {
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN, null));
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN, "  "));
        verify(transferDao, never()).transfer(anyLong(), anyLong(), any());
    }

    @Test
    void shouldReportNoteFailureAfterTransferCompletes() {
        when(noteDao.create(any())).thenThrow(new RuntimeException("mongo down"));

        assertThrows(DataAccessException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN, "Customer request"));
        verify(transferDao).transfer(1L, 2L, BigDecimal.TEN);
    }
    @Test
    void sourceLogFailureStillAttemptsDestinationLog() {
        BigDecimal amount = new BigDecimal("100.00");

        DataAccessException logFailure =
                new DataAccessException("Source log failed", null);

        doThrow(logFailure)
                .when(activityLog)
                .record(99L, 1L, ActionType.TRANSFER,
                        "Wire transfer of 100.00 to account 2");

        PostTransactionException thrown = assertThrows(
                PostTransactionException.class,
                () -> service.wireTransfer(
                        99L, 1L, 2L, amount, "Customer request"));

        assertSame(logFailure, thrown.getCause());
        assertEquals(
                "Transfer completed but the source account activity log could not be saved",
                thrown.getMessage());

        verify(transferDao).transfer(1L, 2L, amount);

        verify(activityLog).record(
                99L, 2L, ActionType.TRANSFER,
                "Wire transfer of 100.00 from account 1");

        verifyNoMoreInteractions(transferDao);
    }
    @Test
    void destinationLogFailurePreservesCompletedTransfer() {
        BigDecimal amount = new BigDecimal("100.00");

        DataAccessException logFailure =
                new DataAccessException("Destination log failed", null);

        doThrow(logFailure)
                .when(activityLog)
                .record(99L, 2L, ActionType.TRANSFER,
                        "Wire transfer of 100.00 from account 1");

        PostTransactionException thrown = assertThrows(
                PostTransactionException.class,
                () -> service.wireTransfer(
                        99L, 1L, 2L, amount, "Customer request"));

        assertSame(logFailure, thrown.getCause());
        assertEquals(
                "Transfer completed but the destination account activity log could not be saved",
                thrown.getMessage());

        verify(transferDao).transfer(1L, 2L, amount);

        verify(activityLog).record(
                99L, 1L, ActionType.TRANSFER,
                "Wire transfer of 100.00 to account 2");

        verifyNoMoreInteractions(transferDao);
    }
}
