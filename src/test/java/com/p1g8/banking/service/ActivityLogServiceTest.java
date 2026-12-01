package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.LogDao;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Log;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// US-40: Employee actions are logged
class ActivityLogServiceTest {

    private LogDao logDao;
    private AccountDao accountDao;
    private ActivityLogService service;

    @BeforeEach
    void setUp() {
        logDao = mock(LogDao.class);
        accountDao = mock(AccountDao.class);
        service = new ActivityLogService(logDao, accountDao);
    }

    @Test
    void shouldRecordActionWithAccountOwner() {
        when(accountDao.findById(1L)).thenReturn(Optional.of(new BankAccount(
                1L, 10L, "1234567890", AccountType.CHECKING, BigDecimal.TEN, AccountStatus.ACTIVE, Instant.now())));

        service.record(99L, 1L, ActionType.FREEZE, "Account frozen");

        ArgumentCaptor<Log> captor = ArgumentCaptor.forClass(Log.class);
        verify(logDao).create(captor.capture());
        assertEquals(99L, captor.getValue().getEmployeeId());
        assertEquals(10L, captor.getValue().getCustomerId());
        assertEquals(1L, captor.getValue().getAccountId());
        assertEquals(ActionType.FREEZE, captor.getValue().getActionType());
        assertEquals("Account frozen", captor.getValue().getDetails());
    }

    @Test
    void shouldReportLogFailure() {
        when(accountDao.findById(1L)).thenReturn(Optional.of(new BankAccount(
                1L, 10L, "1234567890", AccountType.CHECKING, BigDecimal.TEN, AccountStatus.ACTIVE, Instant.now())));
        when(logDao.create(any(Log.class))).thenThrow(new RuntimeException("mongo down"));

        assertThrows(DataAccessException.class, () -> service.record(99L, 1L, ActionType.NOTE, "x"));
    }
}
