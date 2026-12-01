package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * PostgreSQL is the system of record: when the MongoDB write (note or activity log)
 * fails AFTER the PostgreSQL change succeeded, the change must stand, nothing may be
 * compensated or rolled back, and the caller must be told clearly that only the
 * secondary write failed. These tests use mocked DAOs; Mongo DAO exception
 * translation is covered separately by the Mongo DAO tests.
 */
class CrossDatabaseFailureTest {

    private AccountDao accountDao;
    private TransferDao transferDao;
    private AccountNoteDao noteDao;
    private ActivityLogService activityLog;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        transferDao = mock(TransferDao.class);
        noteDao = mock(AccountNoteDao.class);
        activityLog = mock(ActivityLogService.class);
        givenAccount(1L, "500.00", AccountStatus.ACTIVE);
        givenAccount(2L, "50.00", AccountStatus.ACTIVE);
    }

    private void givenAccount(long id, String balance, AccountStatus status) {
        when(accountDao.findById(id)).thenReturn(Optional.of(new BankAccount(
                id, 10L + id, "000000000" + id, AccountType.CHECKING,
                new BigDecimal(balance), status, Instant.now())));
    }

    @Test
    void wireTransferNoteFailureKeepsTransferAndSaysTransferCompleted() {
        RuntimeException mongoFailure = new RuntimeException("mongo down");
        when(noteDao.create(any())).thenThrow(mongoFailure);
        WireTransferService service = new WireTransferService(accountDao, transferDao, noteDao, activityLog);

        DataAccessException thrown = assertThrows(DataAccessException.class,
                () -> service.wireTransfer(99L, 1L, 2L, new BigDecimal("100.00"), "Customer request"));

        assertTrue(thrown.getMessage().contains("Transfer completed"));
        assertSame(mongoFailure, thrown.getCause());
        verify(transferDao).transfer(1L, 2L, new BigDecimal("100.00"));
        verifyNoMoreInteractions(transferDao);
        verify(accountDao, org.mockito.Mockito.never()).updateBalance(anyLong(), any());
    }

    @Test
    void wireTransferLogFailureKeepsTransferAndStillSavesNote() {
        doThrow(new DataAccessException("log down", null))
                .when(activityLog).record(anyLong(), anyLong(), any(), any());
        WireTransferService service = new WireTransferService(accountDao, transferDao, noteDao, activityLog);

        assertThrows(DataAccessException.class,
                () -> service.wireTransfer(99L, 1L, 2L, new BigDecimal("100.00"), "Customer request"));

        verify(transferDao).transfer(1L, 2L, new BigDecimal("100.00"));
        verifyNoMoreInteractions(transferDao);
        verify(noteDao).create(any());
    }

    @Test
    void wireTransferReportsNoteFailureWhenBothMongoWritesFail() {
        when(noteDao.create(any())).thenThrow(new RuntimeException("mongo down"));
        doThrow(new DataAccessException("log down", null))
                .when(activityLog).record(anyLong(), anyLong(), any(), any());
        WireTransferService service = new WireTransferService(accountDao, transferDao, noteDao, activityLog);

        DataAccessException thrown = assertThrows(DataAccessException.class,
                () -> service.wireTransfer(99L, 1L, 2L, new BigDecimal("100.00"), "Customer request"));

        assertTrue(thrown.getMessage().contains("note could not be saved"));
        verify(transferDao).transfer(1L, 2L, new BigDecimal("100.00"));
        verifyNoMoreInteractions(transferDao);
    }

    @Test
    void unfreezeNoteFailureKeepsAccountUnfrozenAndSaysSo() {
        givenAccount(1L, "100.00", AccountStatus.FROZEN);
        when(accountDao.updateStatus(1L, AccountStatus.ACTIVE)).thenReturn(true);
        RuntimeException mongoFailure = new RuntimeException("mongo down");
        when(noteDao.create(any())).thenThrow(mongoFailure);
        AccountFreezeService service = new AccountFreezeService(accountDao, noteDao, activityLog);

        DataAccessException thrown = assertThrows(DataAccessException.class,
                () -> service.unfreezeAccount(99L, 1L, "Reviewed"));

        assertTrue(thrown.getMessage().contains("Account unfrozen"));
        assertSame(mongoFailure, thrown.getCause());
        verify(accountDao).updateStatus(1L, AccountStatus.ACTIVE);
        verify(accountDao, org.mockito.Mockito.never()).updateStatus(1L, AccountStatus.FROZEN);
    }

    @Test
    void freezeLogFailureKeepsAccountFrozen() {
        givenAccount(1L, "100.00", AccountStatus.ACTIVE);
        when(accountDao.updateStatus(1L, AccountStatus.FROZEN)).thenReturn(true);
        doThrow(new DataAccessException("log down", null))
                .when(activityLog).record(anyLong(), anyLong(), any(), any());
        AccountFreezeService service = new AccountFreezeService(accountDao, noteDao, activityLog);

        assertThrows(DataAccessException.class, () -> service.freezeAccount(99L, 1L));

        verify(accountDao).updateStatus(1L, AccountStatus.FROZEN);
        verify(accountDao, org.mockito.Mockito.never()).updateStatus(1L, AccountStatus.ACTIVE);
    }
}
