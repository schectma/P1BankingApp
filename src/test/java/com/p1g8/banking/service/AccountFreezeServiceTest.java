package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// US-24: Freeze account, US-25: Unfreeze account with note
class AccountFreezeServiceTest {

    private AccountDao accountDao;
    private AccountNoteDao noteDao;
    private ActivityLogService activityLog;
    private AccountFreezeService service;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        noteDao = mock(AccountNoteDao.class);
        activityLog = mock(ActivityLogService.class);
        service = new AccountFreezeService(accountDao, noteDao, activityLog);
    }

    private void givenAccount(AccountStatus status) {
        when(accountDao.findById(1L)).thenReturn(Optional.of(new BankAccount(
                1L, 10L, "1234567890", AccountType.CHECKING, new BigDecimal("100.00"), status, Instant.now())));
    }

    @Test
    void shouldFreezeActiveAccount() {
        givenAccount(AccountStatus.ACTIVE);
        when(accountDao.updateStatus(1L, AccountStatus.FROZEN)).thenReturn(true);

        service.freezeAccount(99L, 1L);

        verify(accountDao).updateStatus(1L, AccountStatus.FROZEN);
    }

    @Test
    void shouldLogFreeze() {
        givenAccount(AccountStatus.ACTIVE);
        when(accountDao.updateStatus(1L, AccountStatus.FROZEN)).thenReturn(true);

        service.freezeAccount(99L, 1L);

        verify(activityLog).record(99L, 1L, ActionType.FREEZE, "Account frozen");
    }

    @Test
    void shouldLogUnfreeze() {
        givenAccount(AccountStatus.FROZEN);
        when(accountDao.updateStatus(1L, AccountStatus.ACTIVE)).thenReturn(true);

        service.unfreezeAccount(99L, 1L, "Reviewed");

        verify(activityLog).record(99L, 1L, ActionType.UNFREEZE, "Account unfrozen");
    }

    @Test
    void shouldNotLogRejectedFreeze() {
        givenAccount(AccountStatus.CLOSED);

        assertThrows(InvalidAccountStatusException.class, () -> service.freezeAccount(99L, 1L));

        verify(activityLog, never()).record(anyLong(), anyLong(), any(), any());
    }

    @Test
    void shouldRejectNonActiveAccount() {
        givenAccount(AccountStatus.FROZEN);
        assertThrows(InvalidAccountStatusException.class, () -> service.freezeAccount(99L, 1L));

        givenAccount(AccountStatus.CLOSED);
        assertThrows(InvalidAccountStatusException.class, () -> service.freezeAccount(99L, 1L));
        verify(accountDao, never()).updateStatus(anyLong(), any());
    }

    @Test
    void shouldRejectMissingAccount() {
        when(accountDao.findById(1L)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> service.freezeAccount(99L, 1L));
    }

    @Test
    void shouldRejectInvalidIds() {
        assertThrows(ValidationException.class, () -> service.freezeAccount(0L, 1L));
        assertThrows(ValidationException.class, () -> service.freezeAccount(99L, 0L));
    }

    @Test
    void shouldUnfreezeFrozenAccountAndSaveNote() {
        givenAccount(AccountStatus.FROZEN);
        when(accountDao.updateStatus(1L, AccountStatus.ACTIVE)).thenReturn(true);

        service.unfreezeAccount(99L, 1L, "Verified with customer");

        verify(accountDao).updateStatus(1L, AccountStatus.ACTIVE);
        ArgumentCaptor<AccountNote> captor = ArgumentCaptor.forClass(AccountNote.class);
        verify(noteDao).create(captor.capture());
        assertEquals("Verified with customer", captor.getValue().getText());
        assertEquals(99L, captor.getValue().getEmployeeId());
    }

    @Test
    void shouldRejectUnfreezeWithoutNote() {
        givenAccount(AccountStatus.FROZEN);

        assertThrows(ValidationException.class, () -> service.unfreezeAccount(99L, 1L, null));
        assertThrows(ValidationException.class, () -> service.unfreezeAccount(99L, 1L, "  "));
        verify(accountDao, never()).updateStatus(anyLong(), any());
    }

    @Test
    void shouldRejectUnfreezeOfNonFrozenAccount() {
        givenAccount(AccountStatus.ACTIVE);

        assertThrows(InvalidAccountStatusException.class, () -> service.unfreezeAccount(99L, 1L, "Reviewed"));
        verify(accountDao, never()).updateStatus(anyLong(), any());
    }

    @Test
    void shouldReportNoteFailureAfterUnfreeze() {
        givenAccount(AccountStatus.FROZEN);
        when(accountDao.updateStatus(1L, AccountStatus.ACTIVE)).thenReturn(true);
        when(noteDao.create(any())).thenThrow(new RuntimeException("mongo down"));

        assertThrows(DataAccessException.class, () -> service.unfreezeAccount(99L, 1L, "Reviewed"));
        verify(accountDao).updateStatus(1L, AccountStatus.ACTIVE);
    }
}
